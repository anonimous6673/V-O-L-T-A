const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("services").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("users").where("suspended", "==", false).get());
  await assertFails(unauthDb.collection("orders").where("participantIds", "array-contains", ALICE_UID).get());
});

test("UserProfile: valid creation, PII isolation, and role/score escalation blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  // Valid creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Silva",
      username: "alicesilva",
      bio: "Designer UI/UX",
      roleMode: "BOTH",
      skills: ["Figma", "UI Design"],
      categories: ["design_grafico"],
      verified: false,
      suspended: false,
      planTier: "FREE",
      skillScore: 100,
      skillLevel: "INICIANTE",
      ratingAvg: 0,
      ratingCount: 0,
      completedOrdersCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Private PII doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      notifyOrders: true,
      notifyMessages: true,
      notifyReviews: true,
      acceptedLgpd: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's private PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get());

  // Alice cannot self-promote verified/skillScore/planTier
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      skillScore: 999,
      updatedAt: pastDate(1000),
    })
  );

  // Valid profile edit succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Product Designer Senior",
      updatedAt: pastDate(1000),
    })
  );

  // Query parity: filtered query succeeds, unfiltered fails
  await assertSucceeds(bobDb.collection("users").where("suspended", "==", false).get());
  await assertFails(bobDb.collection("users").get());
});

test("Services: create, update, pause, viewCount increment, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("services").doc("srv_1").set({
      providerId: ALICE_UID,
      providerName: "Alice Silva",
      providerUsername: "alicesilva",
      title: "Design de Interface Mobile Premium",
      description: "Criacao completa de telas em Figma com design system moderno.",
      categoryId: "design_grafico",
      priceBrl: 350.0,
      billingType: "FIXED",
      deliveryDays: 5,
      tags: ["ui", "figma"],
      status: "ACTIVE",
      featured: false,
      viewCount: 0,
      orderCount: 0,
      ratingAvg: 0,
      ratingCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot feature or hijack Alice's service
  await assertFails(bobDb.collection("services").doc("srv_1").update({ title: "Hijacked", updatedAt: pastDate(1000) }));
  await assertFails(aliceDb.collection("services").doc("srv_1").update({ featured: true, updatedAt: pastDate(1000) }));

  // Bob can increment viewCount by +1
  await assertSucceeds(bobDb.collection("services").doc("srv_1").update({ viewCount: 1 }));

  // Alice can pause and edit
  await assertSucceeds(
    aliceDb.collection("services").doc("srv_1").update({
      status: "PAUSED",
      updatedAt: pastDate(1000),
    })
  );

  // Unfiltered list fails; filtered ACTIVE or providerId succeeds
  await assertFails(bobDb.collection("services").get());
  await assertSucceeds(bobDb.collection("services").where("status", "==", "ACTIVE").get());
  await assertSucceeds(aliceDb.collection("services").where("providerId", "==", ALICE_UID).get());
});

test("Orders & Reviews: full lifecycle and strict anti-fake-review rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("services").doc("srv_1").set({
      providerId: ALICE_UID,
      providerName: "Alice Silva",
      providerUsername: "alicesilva",
      title: "Desenvolvimento App Android",
      description: "App nativo em Kotlin e Jetpack Compose.",
      categoryId: "programacao",
      priceBrl: 1200.0,
      billingType: "FIXED",
      deliveryDays: 10,
      status: "ACTIVE",
      featured: false,
      viewCount: 0,
      orderCount: 0,
      ratingAvg: 0,
      ratingCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Bob hires Alice
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_1").set({
      serviceId: "srv_1",
      serviceTitle: "Desenvolvimento App Android",
      categoryId: "programacao",
      clientId: BOB_UID,
      clientName: "Bob Costa",
      providerId: ALICE_UID,
      providerName: "Alice Silva",
      participantIds: [BOB_UID, ALICE_UID],
      requirements: "Preciso de um app de entregas completo.",
      desiredDeadlineDays: 10,
      agreedPriceBrl: 1200.0,
      status: "PENDING",
      reviewed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot review before COMPLETED
  await assertFails(
    bobDb.collection("reviews").doc("ord_1").set({
      orderId: "ord_1",
      serviceId: "srv_1",
      providerId: ALICE_UID,
      clientId: BOB_UID,
      clientName: "Bob Costa",
      qualityRating: 5,
      communicationRating: 5,
      punctualityRating: 5,
      overallRating: 5,
      comment: "Excelente trabalho!",
      reported: false,
      createdAt: pastDate(1000),
    })
  );

  // Alice accepts -> starts -> delivers -> Bob completes
  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").update({ status: "ACCEPTED", updatedAt: pastDate(4000) }));
  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").update({ status: "IN_PROGRESS", updatedAt: pastDate(3000) }));
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "AWAITING_APPROVAL",
      deliveryNote: "APK e codigo enviados.",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(bobDb.collection("orders").doc("ord_1").update({ status: "COMPLETED", updatedAt: pastDate(1000) }));

  // Terminal lock: cannot revert COMPLETED
  await assertFails(bobDb.collection("orders").doc("ord_1").update({ status: "CANCELLED", updatedAt: pastDate(500) }));

  // Now Bob can review
  await assertSucceeds(
    bobDb.collection("reviews").doc("ord_1").set({
      orderId: "ord_1",
      serviceId: "srv_1",
      providerId: ALICE_UID,
      clientId: BOB_UID,
      clientName: "Bob Costa",
      qualityRating: 5,
      communicationRating: 5,
      punctualityRating: 5,
      overallRating: 5,
      comment: "Entrega impecavel e pontual!",
      reported: false,
      createdAt: pastDate(500),
    })
  );
});

test("Conversations & Messages: strict participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_999").firestore();
  const ts = pastDate(5000);
  const convId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessage: "Ola, vamos alinhar os detalhes?",
      lastSenderId: ALICE_UID,
      unreadBy: [BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      conversationId: convId,
      senderId: ALICE_UID,
      senderName: "Alice",
      participantIds: [ALICE_UID, BOB_UID],
      text: "Ola, vamos alinhar os detalhes?",
      createdAt: ts,
    })
  );

  // Outsider Charlie cannot read conversation, direct message, unfiltered list, or Alice's messages
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").get());
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").where("participantIds", "array-contains", ALICE_UID).get()
  );
});

test("Admin Panel: email spoofing rejected, verified owner admin allowed", async () => {
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: "contatojoaovc06@gmail.com",
    email_verified: false,
  }).firestore();

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "contatojoaovc06@gmail.com",
    email_verified: true,
  }).firestore();

  await assertFails(spoofAdminDb.collection("admin_logs").get());
  await assertSucceeds(realAdminDb.collection("admin_logs").get());
  await assertSucceeds(
    realAdminDb.collection("admin_logs").doc("log_1").set({
      adminId: ADMIN_UID,
      adminEmail: "contatojoaovc06@gmail.com",
      action: "VERIFY_USER",
      targetType: "USER",
      targetId: ALICE_UID,
      details: "Perfil verificado apos analise.",
      createdAt: pastDate(500),
    })
  );
});
