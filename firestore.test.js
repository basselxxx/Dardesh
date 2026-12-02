const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_1";
const BOB = "bob_uid_2";
const CHARLIE = "charlie_uid_3";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("public_profiles").where("isDiscoverable", "==", true).get());
  await assertFails(unauth.collection("rooms").where("isPublic", "==", true).get());
  await assertFails(unauth.collection("wall_posts").where("isPublic", "==", true).get());
  await assertFails(unauth.collection("video_calls").where("participantUids", "array-contains", ALICE).get());
});

test("UserProfile: owner can create/update/read; non-owner denied; ghost id rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      username: "Alice_99",
      gender: "female",
      country: "Egypt",
      presence: "available",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      presence: "away",
      customStatus: "In a call",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ username: "Hacked" }));

  // Ghost @DocumentId 'id' field rejected
  await assertFails(
    bobDb.collection("users").doc(BOB).set({
      id: BOB,
      userId: BOB,
      username: "Bob",
      gender: "male",
      presence: "available",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("users").doc(BOB).set({
      userId: BOB,
      username: "Bob",
      gender: "male",
      presence: "available",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );
});

test("PublicProfile: discoverable list query succeeds; unfiltered query fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE).set({
      userId: ALICE,
      username: "Alice_99",
      gender: "female",
      country: "Egypt",
      presence: "available",
      isDiscoverable: true,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("public_profiles").where("isDiscoverable", "==", true).get()
  );
  await assertFails(bobDb.collection("public_profiles").get());
});

test("ChatRoom & RoomMessages: public room creation, filtered message list, sender isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("egypt_cairo").set({
      name: "Cairo Lounge",
      emoji: "🇪🇬",
      region: "Arab World",
      country: "Egypt",
      city: "Cairo",
      creatorId: ALICE,
      creatorName: "Alice_99",
      isPublic: true,
      activeCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("rooms").where("isPublic", "==", true).get()
  );

  await assertSucceeds(
    bobDb.collection("rooms").doc("egypt_cairo").collection("messages").doc("m1").set({
      roomId: "egypt_cairo",
      senderId: BOB,
      senderName: "Bob",
      senderGender: "male",
      senderCountry: "Saudi Arabia",
      text: "Salam everyone!",
      msgType: "text",
      createdAt: now,
    })
  );

  // Spoofing senderId fails
  await assertFails(
    bobDb.collection("rooms").doc("egypt_cairo").collection("messages").doc("m2").set({
      roomId: "egypt_cairo",
      senderId: ALICE,
      senderName: "Alice_99",
      text: "Spoofed!",
      msgType: "text",
      createdAt: now,
    })
  );

  // Filtered list query succeeds; unfiltered fails
  await assertSucceeds(
    aliceDb.collection("rooms").doc("egypt_cairo").collection("messages").where("roomId", "==", "egypt_cairo").get()
  );
  await assertFails(
    aliceDb.collection("rooms").doc("egypt_cairo").collection("messages").get()
  );
});

test("DM Threads & Messages: only participants can read/write", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const threadId = `${ALICE}_${BOB}`;
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("dm_threads").doc(threadId).set({
      participantUids: [ALICE, BOB],
      lastMessage: "Hey Bob!",
      lastSenderId: ALICE,
      otherUserName: "Bob",
      callerName: "Alice_99",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("dm_threads").doc(threadId).collection("messages").doc("dm1").set({
      threadId,
      participantUids: [ALICE, BOB],
      senderId: ALICE,
      senderName: "Alice_99",
      text: "Hey Bob!",
      msgType: "text",
      createdAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("dm_threads").where("participantUids", "array-contains", BOB).get()
  );
  await assertSucceeds(
    bobDb.collection("dm_threads").doc(threadId).collection("messages").where("participantUids", "array-contains", BOB).get()
  );

  // Charlie cannot access Alice-Bob DMs
  await assertFails(charlieDb.collection("dm_threads").doc(threadId).get());
  await assertFails(charlieDb.collection("dm_threads").doc(threadId).collection("messages").doc("dm1").get());
});

test("WallPost: public vs friends-only visibility & likes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const now = new Date(Date.now() - 1000);

  // Friends-only post shared only with Bob
  await assertSucceeds(
    aliceDb.collection("wall_posts").doc("post_friends").set({
      authorId: ALICE,
      authorName: "Alice_99",
      authorGender: "female",
      authorCountry: "Egypt",
      mood: "☕",
      text: "Coffee with friends!",
      visibility: "friends",
      isPublic: false,
      allowedUids: [ALICE, BOB],
      likeCount: 0,
      likedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("wall_posts").doc("post_friends").get());
  await assertFails(charlieDb.collection("wall_posts").doc("post_friends").get());

  // Bob can like Alice's visible post
  await assertSucceeds(
    bobDb.collection("wall_posts").doc("post_friends").update({
      likeCount: 1,
      likedByUids: [BOB],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot edit Alice's post text
  await assertFails(
    bobDb.collection("wall_posts").doc("post_friends").update({
      text: "Edited by Bob",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("FriendRequest: sender creates pending, recipient accepts/declines", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("friend_requests").doc("fr_1").set({
      fromUid: ALICE,
      fromName: "Alice_99",
      fromGender: "female",
      fromCountry: "Egypt",
      toUid: BOB,
      toName: "Bob",
      participantUids: [ALICE, BOB],
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sender cannot self-accept
  await assertFails(
    aliceDb.collection("friend_requests").doc("fr_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Recipient accepts
  await assertSucceeds(
    bobDb.collection("friend_requests").doc("fr_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("VideoCallSession: create ringing, accept active, end terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("video_calls").doc("call_1").set({
      callerId: ALICE,
      callerName: "Alice_99",
      calleeId: BOB,
      calleeName: "Bob",
      participantUids: [ALICE, BOB],
      callType: "video",
      status: "ringing",
      offerSdp: "v=0...",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Charlie denied
  await assertFails(charlieDb.collection("video_calls").doc("call_1").get());

  // Bob accepts
  await assertSucceeds(
    bobDb.collection("video_calls").doc("call_1").update({
      status: "active",
      answerSdp: "v=0...",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // End call
  await assertSucceeds(
    aliceDb.collection("video_calls").doc("call_1").update({
      status: "ended",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock: cannot reopen ended call
  await assertFails(
    bobDb.collection("video_calls").doc("call_1").update({
      status: "active",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
