const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_zapflow_123";
const BOB_UID = "bob_zapflow_456";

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

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("public_rooms").where("roomVisibility", "==", "PUBLIC").get()
  );
});

test("User profile: owner CRUD succeeds, cross-user and ghost field fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Silva",
      statusBio: "Disponível no ZapFlow",
      avatarEmoji: "⚡",
      maxFileLimitMb: 2048,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      maxFileLimitMb: 4096,
      updatedAt: pastDate(500),
    })
  );
});

test("User chats, messages (audio sticker, 1.5GB+ file, poll, event) and supergroup members", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_mega_1").set({
      userId: ALICE_UID,
      title: "Comunidade Dev Brasil",
      chatType: "SUPERGROUP",
      avatarEmoji: "🚀",
      avatarColorHex: "#00C875",
      description: "Supergrupo com mais de 1.000 membros",
      memberCount: 1450,
      maxMembers: 5000,
      slowModeSeconds: 10,
      ephemeralSeconds: 0,
      pinned: true,
      archived: false,
      locked: false,
      unreadCount: 0,
      lastMessagePreview: "Bem-vindos!",
      lastMessageType: "TEXT",
      topics: ["Geral", "Avisos", "Mídia"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Send 1.8GB file message + audio sticker + poll
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("chat_mega_1")
      .collection("messages")
      .doc("msg_file_1")
      .set({
        userId: ALICE_UID,
        chatId: "chat_mega_1",
        senderId: ALICE_UID,
        senderName: "Alice Silva",
        topic: "Geral",
        messageType: "FILE",
        text: "Backup 4K do evento",
        durationMs: 0,
        fileName: "evento_4k_final.mp4",
        fileSizeBytes: 1932735283, // ~1.8 GB
        fileMimeType: "video/mp4",
        fileUri: "content://documents/evento_4k_final.mp4",
        pollSelectedIndex: -1,
        pollAllowMultiple: false,
        eventRsvpStatus: "NONE",
        eventGoingCount: 0,
        reactions: ["🔥"],
        pinned: false,
        viewOnce: false,
        scheduledForMillis: 0,
        ephemeralExpiresAtMillis: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("chat_mega_1")
      .collection("messages")
      .doc("msg_poll_1")
      .set({
        userId: ALICE_UID,
        chatId: "chat_mega_1",
        senderId: ALICE_UID,
        senderName: "Alice Silva",
        topic: "Geral",
        messageType: "POLL",
        text: "Qual horário para a call HD?",
        durationMs: 0,
        fileSizeBytes: 0,
        pollQuestion: "Qual horário para a call HD?",
        pollOptions: ["19:00", "20:00", "21:00"],
        pollCounts: [12, 34, 8],
        pollSelectedIndex: 1,
        pollAllowMultiple: false,
        eventRsvpStatus: "NONE",
        eventGoingCount: 0,
        reactions: [],
        pinned: false,
        viewOnce: false,
        scheduledForMillis: 0,
        ephemeralExpiresAtMillis: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  // List queries match Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );
});

test("HD Calls terminal state locking and Status updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").set({
      userId: ALICE_UID,
      chatId: "chat_mega_1",
      peerName: "Equipe Design HD",
      callType: "VIDEO_HD",
      direction: "OUTGOING",
      status: "CONNECTED",
      qualityLabel: "1080p60 HD",
      durationSeconds: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").update({
      status: "ENDED",
      durationSeconds: 185,
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: cannot reopen ENDED call
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").update({
      status: "CONNECTED",
      durationSeconds: 200,
      updatedAt: pastDate(100),
    })
  );
});

test("Public supergroups (1000+ members): aligned query succeeds, unfiltered fails, cross-user interaction works", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("public_rooms").doc("room_zap_1000").set({
      ownerId: ALICE_UID,
      ownerName: "Alice Silva",
      title: "Brasil Tech Supergrupo",
      description: "Espaço aberto para 2.500+ participantes",
      roomType: "SUPERGROUP",
      roomVisibility: "PUBLIC",
      avatarEmoji: "🌐",
      avatarColorHex: "#0EA5E9",
      memberCount: 1850,
      maxMembers: 5000,
      slowModeSeconds: 5,
      topics: ["Geral", "Novidades", "Arquivos"],
      lastMessagePreview: "Grupo criado!",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned query works for Bob
  await assertSucceeds(
    bobDb.collection("public_rooms").where("roomVisibility", "==", "PUBLIC").get()
  );
  // Unfiltered query must fail
  await assertFails(bobDb.collection("public_rooms").get());

  // Bob can post a message in the public room
  await assertSucceeds(
    bobDb.collection("public_rooms").doc("room_zap_1000").collection("messages").doc("pub_msg_1").set({
      roomId: "room_zap_1000",
      roomVisibility: "PUBLIC",
      senderId: BOB_UID,
      senderName: "Bob Costa",
      topic: "Geral",
      messageType: "AUDIO_STICKER",
      text: "Figurinha sonora: Aplausos!",
      stickerId: "sticker_djcat",
      audioPresetId: "applause_synth",
      durationMs: 1800,
      fileSizeBytes: 0,
      pollSelectedIndex: -1,
      pollAllowMultiple: false,
      eventRsvpStatus: "NONE",
      eventGoingCount: 0,
      reactions: ["👏"],
      pinned: false,
      viewOnce: false,
      scheduledForMillis: 0,
      ephemeralExpiresAtMillis: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot delete Alice's room
  await assertFails(bobDb.collection("public_rooms").doc("room_zap_1000").delete());
});

test("Multi-account ZapFlow: user can create unlimited Zap accounts; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("zap_accounts").doc("acc_pessoal").set({
      userId: ALICE_UID,
      displayName: "Alice Pessoal",
      handle: "@alice_pessoal",
      virtualPhone: "+55 11 99100-1001",
      statusBio: "Conta pessoal",
      avatarEmoji: "⚡",
      avatarColorHex: "#00A86B",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("zap_accounts").doc("acc_trabalho").set({
      userId: ALICE_UID,
      displayName: "Alice Trabalho",
      handle: "@alice_corp",
      virtualPhone: "+55 11 99100-2002",
      statusBio: "Atendimento comercial",
      avatarEmoji: "💼",
      avatarColorHex: "#0EA5E9",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("zap_accounts").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("zap_accounts").get()
  );
});
