const { describe, it, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const { readFileSync } = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails
} = require("@firebase/rules-unit-testing");
const firebase = require("firebase/compat/app");
require("firebase/compat/firestore");

const PROJECT_ID = "gen-lang-client-0072365360";
const [HOST, PORT_STR] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const PORT = Number(PORT_STR);

let testEnv;

function serverTimestamp() {
  return firebase.firestore.FieldValue.serverTimestamp();
}

function validUser(uid) {
  return {
    uid,
    displayName: "Ali Test",
    email: "ali@example.com",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
}

function validScan(ownerId, overrides = {}) {
  return {
    ownerId,
    rawValue: "https://k9rde.github.io/QR/",
    displayValue: "https://k9rde.github.io/QR/",
    formatCode: 256,
    formatLabel: "QR Code",
    contentType: "URL",
    source: "GENERATED",
    favorite: false,
    note: "",
    scanCount: 1,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides
  };
}

describe("BarqScan Firestore Security Rules", () => {
  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host: HOST,
        port: PORT,
        rules: readFileSync("firestore.rules", "utf8")
      }
    });
  });

  after(async () => {
    if (testEnv) {
      await testEnv.cleanup();
    }
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  it("denies unauthenticated reads and writes", async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(anonDb.collection("users").doc("userA").get());
    await assertFails(anonDb.collection("users").doc("userA").collection("scans").doc("scan1").get());
    await assertFails(
      anonDb.collection("users").doc("userA").collection("scans").doc("scan1").set(validScan("userA"))
    );
  });

  it("allows owner to create, read, update, and delete own profile and scans", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();

    await assertSucceeds(aliceDb.collection("users").doc("alice").set(validUser("alice")));
    await assertSucceeds(aliceDb.collection("users").doc("alice").get());
    await assertSucceeds(
      aliceDb.collection("users").doc("alice").update({
        displayName: "Ali Updated",
        updatedAt: serverTimestamp()
      })
    );

    const scanRef = aliceDb.collection("users").doc("alice").collection("scans").doc("scan_001");
    await assertSucceeds(scanRef.set(validScan("alice")));
    await assertSucceeds(
      aliceDb.collection("users").doc("alice").collection("scans").doc("scan_event").set(
        validScan("alice", { contentType: "EVENT", rawValue: "BEGIN:VEVENT\nSUMMARY:Test\nEND:VEVENT" })
      )
    );
    await assertSucceeds(scanRef.get());

    await assertSucceeds(
      scanRef.update({
        favorite: true,
        note: "رابط مهم",
        scanCount: 2,
        updatedAt: serverTimestamp()
      })
    );

    const snap = await assertSucceeds(
      aliceDb.collection("users").doc("alice").collection("scans").orderBy("updatedAt", "desc").get()
    );
    assert.equal(snap.size, 2);

    await assertSucceeds(scanRef.delete());
  });

  it("denies cross-user reads, creates, updates, and deletes", async () => {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore();
      await adminDb.collection("users").doc("alice").set(validUser("alice"));
      await adminDb.collection("users").doc("alice").collection("scans").doc("scan_001").set(validScan("alice"));
    });

    const bobDb = testEnv.authenticatedContext("bob").firestore();
    await assertFails(bobDb.collection("users").doc("alice").get());
    await assertFails(bobDb.collection("users").doc("alice").collection("scans").doc("scan_001").get());
    await assertFails(bobDb.collection("users").doc("alice").collection("scans").get());
    await assertFails(
      bobDb.collection("users").doc("alice").collection("scans").doc("scan_002").set(validScan("alice"))
    );
    await assertFails(
      bobDb.collection("users").doc("alice").collection("scans").doc("scan_001").update({
        favorite: true,
        updatedAt: serverTimestamp()
      })
    );
    await assertFails(
      bobDb.collection("users").doc("alice").collection("scans").doc("scan_001").delete()
    );
  });

  it("rejects invalid scan fields, spoofed ownerId, or immutable field tampering", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const scansCol = aliceDb.collection("users").doc("alice").collection("scans");

    // Spoofed ownerId
    await assertFails(scansCol.doc("bad_owner").set(validScan("bob")));

    // Invalid contentType
    await assertFails(scansCol.doc("bad_type").set(validScan("alice", { contentType: "HACKED" })));

    // Invalid scanId characters
    await assertFails(scansCol.doc("bad$id").set(validScan("alice")));

    // Create valid doc, then try mutating rawValue (immutable) or omitting updatedAt
    const scanRef = scansCol.doc("immutable_test");
    await assertSucceeds(scanRef.set(validScan("alice")));
    await assertFails(
      scanRef.update({
        rawValue: "https://evil.example",
        updatedAt: serverTimestamp()
      })
    );
    await assertFails(scanRef.update({ favorite: true }));
  });
});
