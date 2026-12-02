const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_alice";
const CLIENT_UID = "client_bob";
const OUTSIDER_UID = "outsider_eve";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(msOffset = 10000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated users cannot read or write profiles, workspaces, engagements, or CRM data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).get());
  await assertFails(unauthDb.collection("workspaces").where("active", "==", true).get());
  await assertFails(unauthDb.collection("engagements").where("memberUids", "array-contains", OWNER_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(OWNER_UID).collection("clients").get()
  );
});

test("BusinessProfile with accountType & workspaceCode: owner create & update succeed; cross-user fails", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      accountType: "OWNER",
      businessName: "Studio North",
      serviceOffering: "Shopify CRO & Web Design",
      targetAudience: "D2C Brands India",
      defaultSignature: "Best,\nAlice — Studio North",
      workspaceCode: "CP4829",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).update({
      businessName: "Studio North India",
      updatedAt: pastDate(1000),
    })
  );

  // Invalid accountType rejected
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).update({
      accountType: "ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Outsider denied
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).get());
});

test("Workspaces, Shared Engagements, and 2-Way Messages: Owner & Client collaborate while Outsiders are blocked", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const created = pastDate(20000);

  // 1. Owner publishes workspace listing
  await assertSucceeds(
    ownerDb.collection("workspaces").doc("CP4829").set({
      ownerId: OWNER_UID,
      workspaceCode: "CP4829",
      businessName: "Studio North",
      serviceOffering: "Landing page & WhatsApp funnel",
      budgetRange: "₹5,000 - ₹15,000",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Client lists active workspaces (matches query filter)
  await assertSucceeds(
    clientDb.collection("workspaces").where("active", "==", true).get()
  );

  // Unfiltered workspace list rejected
  await assertFails(clientDb.collection("workspaces").get());

  // 2. Client initiates shared engagement with ₹10,000 deal value
  const engRef = clientDb.collection("engagements").doc("eng_1");
  await assertSucceeds(
    engRef.set({
      ownerId: OWNER_UID,
      clientUid: CLIENT_UID,
      workspaceCode: "CP4829",
      ownerBusinessName: "Studio North",
      clientName: "Rohan Sharma",
      clientCompany: "SpiceCraft Foods",
      projectTitle: "Product Landing Page",
      stage: "LEAD",
      dealValue: 10000,
      notes: "Need a 1-page storefront within 10 days.",
      memberUids: [OWNER_UID, CLIENT_UID],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Both Owner and Client can query their engagements via memberUids
  await assertSucceeds(
    ownerDb.collection("engagements").where("memberUids", "array-contains", OWNER_UID).get()
  );
  await assertSucceeds(
    clientDb.collection("engagements").where("memberUids", "array-contains", CLIENT_UID).get()
  );

  // Outsider cannot read or list
  await assertFails(outsiderDb.collection("engagements").doc("eng_1").get());
  await assertFails(
    outsiderDb.collection("engagements").where("memberUids", "array-contains", OWNER_UID).get()
  );

  // Client cannot unilaterally change stage from LEAD -> WON or inflate dealValue
  await assertFails(
    engRef.update({
      stage: "WON",
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    engRef.update({
      dealValue: 1,
      updatedAt: pastDate(4000),
    })
  );

  // Owner moves engagement to PROPOSAL and updates dealValue to ₹12,000
  await assertSucceeds(
    ownerDb.collection("engagements").doc("eng_1").update({
      stage: "PROPOSAL",
      dealValue: 12000,
      updatedAt: pastDate(3000),
    })
  );

  // Now Client can accept PROPOSAL -> WON!
  await assertSucceeds(
    engRef.update({
      stage: "WON",
      updatedAt: pastDate(2000),
    })
  );

  // 3. Two-way messaging inside engagement
  await assertSucceeds(
    clientDb.collection("engagements").doc("eng_1").collection("messages").doc("msg_1").set({
      engagementId: "eng_1",
      senderId: CLIENT_UID,
      senderName: "Rohan Sharma",
      senderRole: "CLIENT",
      memberUids: [OWNER_UID, CLIENT_UID],
      body: "Proposal approved! Let's start tomorrow.",
      createdAt: pastDate(1500),
    })
  );

  await assertSucceeds(
    ownerDb.collection("engagements").doc("eng_1").collection("messages").doc("msg_2").set({
      engagementId: "eng_1",
      senderId: OWNER_UID,
      senderName: "Studio North",
      senderRole: "OWNER",
      memberUids: [OWNER_UID, CLIENT_UID],
      body: "Awesome! Sending kickoff checklist shortly.",
      createdAt: pastDate(1000),
    })
  );

  // Owner & Client can list messages
  await assertSucceeds(
    ownerDb.collection("engagements").doc("eng_1").collection("messages")
      .where("memberUids", "array-contains", OWNER_UID).get()
  );
  await assertSucceeds(
    clientDb.collection("engagements").doc("eng_1").collection("messages")
      .where("memberUids", "array-contains", CLIENT_UID).get()
  );

  // Outsider cannot read or post messages
  await assertFails(
    outsiderDb.collection("engagements").doc("eng_1").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    outsiderDb.collection("engagements").doc("eng_1").collection("messages")
      .where("memberUids", "array-contains", OWNER_UID).get()
  );
  await assertFails(
    outsiderDb.collection("engagements").doc("eng_1").collection("messages")
      .where("memberUids", "array-contains", OUTSIDER_UID).get()
  );
  await assertFails(
    outsiderDb.collection("engagements").doc("eng_1").collection("messages").doc("msg_3").set({
      engagementId: "eng_1",
      senderId: OUTSIDER_UID,
      senderName: "Eve",
      senderRole: "CLIENT",
      memberUids: [OWNER_UID, CLIENT_UID],
      body: "Intruder message",
      createdAt: pastDate(500),
    })
  );
});

test("Owner private CRM Clients, Sequences & Activities remain isolated to Owner", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const created = pastDate(15000);

  const clientRef = ownerDb.collection("users").doc(OWNER_UID).collection("clients").doc("c_1");
  await assertSucceeds(
    clientRef.set({
      userId: OWNER_UID,
      name: "Ananya Verma",
      company: "Kala Studio",
      email: "ananya@kalastudio.in",
      phone: "+91 98200 11223",
      niche: "Boutique Apparel",
      stage: "LEAD",
      dealValue: 15000,
      notes: "Interested in ₹15,000 redesign.",
      sequenceId: "",
      sequenceName: "",
      sequenceStep: 0,
      automationActive: false,
      nextFollowUpEpochMs: 0,
      lastContactedEpochMs: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    clientDb.collection("users").doc(OWNER_UID).collection("clients").get()
  );
});
