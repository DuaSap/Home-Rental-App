// Firestore rules tests. Run: npm test  (starts the emulator, runs, stops it)
// Each "app:" test copies a write/read the Android app really does (data/Repositories.kt).
// Each "attack:" test is something the rules must refuse.
import { test, before, beforeEach, after } from 'node:test';
import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import {
  doc, getDoc, setDoc, updateDoc, deleteDoc, addDoc, collection, query, where, getDocs,
  runTransaction, writeBatch, orderBy, limit,
} from 'firebase/firestore';

let env;
const OWNER = 'own', OWNER2 = 'own2', TENANT = 'ten', STRANGER = 'str';
const R1 = 'R1aaaaaa', R2 = 'R2bbbbbb';

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-sunlit',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8085 },
  });
});
after(async () => { await env.cleanup(); });

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const seed = {
      [`users/${OWNER}`]: { id: OWNER, name: 'Chị Hoà', role: 'owner', roomId: '', phone: '0901' },
      [`users/${OWNER2}`]: { id: OWNER2, name: 'Anh Tư', role: 'owner', roomId: '' },
      [`users/${TENANT}`]: { id: TENANT, name: 'Nguyễn Văn An', role: 'tenant', roomId: R1, phone: '0902' },
      [`users/${STRANGER}`]: { id: STRANGER, name: 'Người lạ', role: 'tenant', roomId: '', phone: '0903' },
      [`rooms/${R1}`]: { roomId: R1, roomNumber: '101', ownerId: OWNER, maxPeople: 2, currentPeople: 1, tenants: [TENANT], price: 2000000 },
      [`rooms/${R2}`]: { roomId: R2, roomNumber: '201', ownerId: OWNER2, maxPeople: 1, currentPeople: 0, tenants: [], price: 1500000 },
      ['bills_final/B1']: { roomId: R1, month: '2026-11', status: 'unpaid', total: 2450000, timestamp: 1 },
      ['bills/M1']: { roomId: R1, month: '2026-11', electric: 1200, water: 50, timestamp: 1 },
      [`tenant_forms/${TENANT}`]: { uid: TENANT, roomId: R1, name: 'Nguyễn Văn An', cccd: '001099012345' },
      ['tenant_reports/I1']: { uid: TENANT, roomId: R1, description: 'Vòi nước rỉ', status: 'pending', timestamp: 1 },
      [`messages/${R1}/chat/m1`]: { senderId: TENANT, content: 'Chào chị', timestamp: 1 },
      ['announcements/A1']: { ownerId: OWNER, roomId: R1, roomIds: [R1], kind: 'notice', message: 'Cúp nước', timestamp: 1 },
    };
    for (const [path, data] of Object.entries(seed)) await setDoc(doc(db, path), data);
  });
});

const as = (uid) => env.authenticatedContext(uid).firestore();

// ============================================================ app flows that must work

test('app: sign-up writes the profile, then the role picker merges the role', async () => {
  const db = as('new');
  await assertSucceeds(setDoc(doc(db, 'users/new'), { id: 'new', name: 'Bình', email: 'b@x.vn', phone: '', createdAt: 1 }, { merge: true }));
  await assertSucceeds(setDoc(doc(db, 'users/new'), { role: 'owner', name: 'Bình' }, { merge: true }));
  await assertSucceeds(getDoc(doc(db, 'users/new')));
});

test('app: reading a profile that does not exist is allowed (splash screen)', async () => {
  await assertSucceeds(getDoc(doc(as('ghost'), 'users/ghost')));
});

test('app: owner creates a room and lists own rooms', async () => {
  const db = as(OWNER);
  await assertSucceeds(getDoc(doc(db, 'rooms/NEWCODE1')));
  await assertSucceeds(setDoc(doc(db, 'rooms/NEWCODE1'), { roomId: 'NEWCODE1', roomNumber: '102', price: 1, address: '', ownerId: OWNER, maxPeople: 2, currentPeople: 0, tenants: [] }));
  await assertSucceeds(getDocs(query(collection(db, 'rooms'), where('ownerId', '==', OWNER))));
  await assertSucceeds(updateDoc(doc(db, `rooms/${R1}`), { roomNumber: '101A', price: 2100000, address: 'x', maxPeople: 3 }));
});

test('app: room code is checked and written in one transaction (no overwrite on a clash)', async () => {
  const o = as(OWNER), o2 = as(OWNER2);
  const room = (owner) => ({ roomId: 'A123456', roomNumber: '301', ownerId: owner, maxPeople: 2, currentPeople: 0, tenants: [], price: 1 });
  const createIfFree = (db, owner) => runTransaction(db, async (tx) => {
    const ref = doc(db, 'rooms/A123456');
    if ((await tx.get(ref)).exists()) return false;
    tx.set(ref, room(owner)); return true;
  });
  assert.equal(await createIfFree(o, OWNER), true);
  assert.equal(await createIfFree(o2, OWNER2), false);   // code taken: the app picks another
  assert.equal(await createIfFree(o, OWNER), false);     // even the same owner never overwrites
  await assertFails(setDoc(doc(o2, 'rooms/A123456'), room(OWNER2)));  // a blind write over it is refused too
});

test('app: join request -> owner accepts in one transaction', async () => {
  const t = as(STRANGER);
  await assertSucceeds(getDoc(doc(t, `rooms/${R1}`)));
  await assertSucceeds(getDocs(query(collection(t, 'room_requests'), where('tenantId', '==', STRANGER))));
  await assertSucceeds(setDoc(doc(t, `room_requests/${R1}_${STRANGER}`), { roomId: R1, tenantId: STRANGER, status: 'pending', timestamp: 1, tenantName: 'Người lạ', tenantPhone: '0903' }));

  const o = as(OWNER);
  await assertSucceeds(getDocs(query(collection(o, 'room_requests'), where('roomId', 'in', [R1]))));
  await assertSucceeds(runTransaction(o, async (tx) => {
    const room = await tx.get(doc(o, `rooms/${R1}`));
    const tenants = [...room.data().tenants, STRANGER];
    tx.update(doc(o, `users/${STRANGER}`), { roomId: R1 });
    tx.update(doc(o, `rooms/${R1}`), { tenants, currentPeople: tenants.length });
    tx.update(doc(o, `room_requests/${R1}_${STRANGER}`), { status: 'accepted', decidedAt: 2 });
    tx.set(doc(o, `room_stays/${R1}_${STRANGER}_2`), { roomId: R1, ownerId: OWNER, tenantId: STRANGER, tenantName: 'Người lạ', tenantPhone: '0903', joinedAt: 2, leftAt: 0, leftReason: '' });
  }));
  // now the new tenant sees the room's data
  await assertSucceeds(getDocs(query(collection(t, 'bills_final'), where('roomId', '==', R1))));
});

test('app: tenant re-sends after a rejection, and can cancel', async () => {
  const t = as(STRANGER), o = as(OWNER);
  const ref = (db) => doc(db, `room_requests/${R1}_${STRANGER}`);
  await assertSucceeds(setDoc(ref(t), { roomId: R1, tenantId: STRANGER, status: 'pending', timestamp: 1 }));
  await assertSucceeds(updateDoc(ref(o), { status: 'rejected', decidedAt: 2 }));
  await assertSucceeds(getDoc(ref(t)));
  await assertSucceeds(setDoc(ref(t), { roomId: R1, tenantId: STRANGER, status: 'pending', timestamp: 3 }));
  await assertSucceeds(deleteDoc(ref(t)));
});

test('app: owner screens read everything of their rooms (whereIn, 10 rooms per query)', async () => {
  const o = as(OWNER);
  const mine = [R1];
  for (let i = 0; i < 9; i++) {
    const id = `R3room${i}`;
    await setDoc(doc(o, `rooms/${id}`), { roomId: id, roomNumber: `30${i}`, ownerId: OWNER, maxPeople: 1, currentPeople: 0, tenants: [] });
    mine.push(id);
  }
  for (const c of ['bills_final', 'bills', 'room_requests', 'tenant_reports', 'tenant_forms']) {
    await assertSucceeds(getDocs(query(collection(o, c), where('roomId', 'in', mine))));
  }
  // one room that is not theirs makes the whole query fail
  await assertFails(getDocs(query(collection(o, 'bills_final'), where('roomId', 'in', [R1, R2]))));
  await assertSucceeds(getDoc(doc(o, `users/${TENANT}`)));
  await assertSucceeds(getDoc(doc(o, `tenant_forms/${TENANT}`)));
  await assertSucceeds(getDocs(query(collection(o, `messages/${R1}/chat`), orderBy('timestamp', 'desc'), limit(1))));
  await assertSucceeds(getDocs(query(collection(o, `messages/${R1}/chat`), where('timestamp', '>', 0))));
  await assertSucceeds(getDocs(query(collection(o, 'announcements'), where('ownerId', '==', OWNER))));
});

test('app: owner bills, readings, issues, forms, announcements', async () => {
  const o = as(OWNER);
  await assertSucceeds(getDocs(query(collection(o, 'bills'), where('roomId', '==', R1), where('month', '==', '2026-12'))));
  await assertSucceeds(addDoc(collection(o, 'bills'), { roomId: R1, month: '2026-12', electric: 1300, water: 55, timestamp: 2 }));
  await assertSucceeds(getDocs(query(collection(o, 'bills_final'), where('roomId', '==', R1), where('month', '==', '2026-12'))));
  await assertSucceeds(addDoc(collection(o, 'bills_final'), { roomId: R1, month: '2026-12', status: 'unpaid', total: 1 }));
  await assertSucceeds(setDoc(doc(o, 'bills_final/B1'), { total: 2500000, note: 'Sửa số nước' }, { merge: true }));
  await assertSucceeds(updateDoc(doc(o, 'bills_final/B1'), { status: 'paid', paidAt: 3 }));
  await assertSucceeds(updateDoc(doc(o, 'tenant_reports/I1'), { status: 'accepted', ownerNote: 'Thợ qua 16h', updatedAt: 3 }));
  await assertSucceeds(setDoc(doc(o, `tenant_forms/${TENANT}`), { exported: true }, { merge: true }));
  const b = writeBatch(o);
  b.set(doc(collection(o, 'announcements')), { ownerId: OWNER, roomId: R1, roomIds: [R1], kind: 'notice', topic: 'Nước', message: 'Cúp nước', timestamp: 4 });
  await assertSucceeds(b.commit());
  await assertSucceeds(addDoc(collection(o, `messages/${R1}/chat`), { senderId: OWNER, content: 'Nhắc tiền', timestamp: 5 }));
});

test('app: tenant screens and actions', async () => {
  const t = as(TENANT);
  await assertSucceeds(getDoc(doc(t, `users/${OWNER}`)));
  await assertSucceeds(getDoc(doc(t, `rooms/${R1}`)));
  await assertSucceeds(getDocs(query(collection(t, 'bills_final'), where('roomId', '==', R1))));
  await assertSucceeds(getDocs(query(collection(t, 'bills'), where('roomId', '==', R1))));
  await assertSucceeds(getDocs(query(collection(t, 'tenant_reports'), where('uid', '==', TENANT))));
  await assertSucceeds(getDocs(query(collection(t, 'announcements'), where('roomId', '==', R1))));
  await assertSucceeds(getDocs(query(collection(t, `messages/${R1}/chat`))));
  await assertSucceeds(updateDoc(doc(t, 'bills_final/B1'), { status: 'reported', reportedAt: 2 }));
  await assertSucceeds(addDoc(collection(t, 'tenant_reports'), { uid: TENANT, roomId: R1, roomName: 'P.101', category: 'Nước', description: 'x', imageUrl: null, imagePublicId: null, status: 'pending', timestamp: 2 }));
  await assertSucceeds(getDoc(doc(t, `tenant_forms/${TENANT}`)));
  await assertSucceeds(setDoc(doc(t, `tenant_forms/${TENANT}`), { uid: TENANT, roomId: R1, name: 'An', cccd: '001' }));
  await assertSucceeds(addDoc(collection(t, `messages/${R1}/chat`), { senderId: TENANT, content: 'Dạ', timestamp: 3 }));
  await assertSucceeds(setDoc(doc(t, `users/${TENANT}`), { name: 'An', phone: '0999' }, { merge: true }));
});

test('app: owner removes a tenant (transaction)', async () => {
  const o = as(OWNER);
  await assertSucceeds(runTransaction(o, async (tx) => {
    const room = await tx.get(doc(o, `rooms/${R1}`));
    const user = await tx.get(doc(o, `users/${TENANT}`));
    const tenants = room.data().tenants.filter((x) => x !== TENANT);
    tx.update(doc(o, `rooms/${R1}`), { tenants, currentPeople: tenants.length });
    if (user.exists() && user.data().roomId === R1) tx.update(doc(o, `users/${TENANT}`), { roomId: '' });
  }));
});

test('app: owner deletes a room with all its data (same order as RoomRepo.delete)', async () => {
  const o = as(OWNER);
  const u = await getDoc(doc(o, `users/${TENANT}`));
  if (u.data().roomId === R1) await assertSucceeds(updateDoc(doc(o, `users/${TENANT}`), { roomId: '' }));
  for (const c of ['room_requests', 'bills', 'bills_final', 'tenant_reports', 'tenant_forms', 'announcements']) {
    let q = query(collection(o, c), where('roomId', '==', R1));
    if (c === 'announcements') q = query(q, where('ownerId', '==', OWNER));
    const snap = await assertSucceeds(getDocs(q));
    const b = writeBatch(o); snap.docs.forEach((d) => b.delete(d.ref));
    await assertSucceeds(b.commit());
  }
  const chat = await assertSucceeds(getDocs(collection(o, `messages/${R1}/chat`)));
  for (const d of chat.docs) await assertSucceeds(deleteDoc(d.ref));
  await assertSucceeds(deleteDoc(doc(o, `rooms/${R1}`)));
});

test('app: tenant deletes their account (same order as deleteTenant)', async () => {
  const t = as(TENANT);
  await assertSucceeds(runTransaction(t, async (tx) => {
    const room = await tx.get(doc(t, `rooms/${R1}`));
    const tenants = room.data().tenants.filter((x) => x !== TENANT);
    tx.update(doc(t, `rooms/${R1}`), { tenants, currentPeople: tenants.length });
  }));
  const reqs = await assertSucceeds(getDocs(query(collection(t, 'room_requests'), where('tenantId', '==', TENANT))));
  const b = writeBatch(t);
  reqs.docs.forEach((d) => b.delete(d.ref));
  b.delete(doc(t, `tenant_forms/${TENANT}`));
  b.delete(doc(t, `users/${TENANT}`));
  await assertSucceeds(b.commit());
});

test('app: tenant history (room_stays): owner lists, closes, tenant closes own on account delete', async () => {
  const o = as(OWNER), t = as(TENANT);
  const stay = { roomId: R1, ownerId: OWNER, tenantId: TENANT, tenantName: 'An', tenantPhone: '0902', joinedAt: 5, leftAt: 0, leftReason: '' };
  await assertSucceeds(setDoc(doc(o, `room_stays/${R1}_${TENANT}_5`), stay));
  await assertSucceeds(getDocs(query(collection(o, 'room_stays'), where('ownerId', '==', OWNER), where('roomId', '==', R1))));
  await assertSucceeds(getDocs(query(collection(o, 'room_stays'), where('ownerId', '==', OWNER), where('roomId', '==', R1), where('tenantId', '==', TENANT), where('leftAt', '==', 0))));
  // tenant closes their own stay (account deletion)
  await assertSucceeds(getDocs(query(collection(t, 'room_stays'), where('tenantId', '==', TENANT), where('leftAt', '==', 0))));
  await assertSucceeds(updateDoc(doc(t, `room_stays/${R1}_${TENANT}_5`), { leftAt: 9, leftReason: 'account_deleted' }));
  // closed record for a tenant from before history, then room deletion clears it
  await assertSucceeds(setDoc(doc(o, `room_stays/${R1}_old_1`), { ...stay, tenantId: 'old', joinedAt: 1, leftAt: 3, leftReason: 'removed' }));
  await assertSucceeds(deleteDoc(doc(o, `room_stays/${R1}_old_1`)));
});

test('attack: tenant history forged, read or rewritten by others', async () => {
  const o = as(OWNER), t = as(TENANT), s = as(STRANGER), o2 = as(OWNER2);
  const stay = { roomId: R1, ownerId: OWNER, tenantId: TENANT, tenantName: 'An', tenantPhone: '0902', joinedAt: 5, leftAt: 0, leftReason: '' };
  await env.withSecurityRulesDisabled(async (ctx) => setDoc(doc(ctx.firestore(), 'room_stays/S1'), stay));
  await assertFails(getDoc(doc(s, 'room_stays/S1')));
  await assertFails(getDoc(doc(o2, 'room_stays/S1')));
  await assertFails(getDocs(query(collection(o2, 'room_stays'), where('roomId', '==', R1))));
  await assertFails(setDoc(doc(o2, 'room_stays/X'), { ...stay, ownerId: OWNER2 }));          // not their room
  await assertFails(setDoc(doc(t, 'room_stays/X'), { ...stay, ownerId: TENANT }));           // tenant writes history
  await assertFails(updateDoc(doc(o, 'room_stays/S1'), { joinedAt: 1 }));                    // rewrite start date
  await assertFails(updateDoc(doc(t, 'room_stays/S1'), { tenantName: 'Khác', leftAt: 9 }));   // rename
  await assertFails(deleteDoc(doc(t, 'room_stays/S1')));                                     // tenant erases it
  await assertSucceeds(updateDoc(doc(o, 'room_stays/S1'), { leftAt: 9, leftReason: 'removed' }));
  await assertFails(updateDoc(doc(o, 'room_stays/S1'), { leftAt: 10 }));                     // closed is final
});

// ============================================================ attacks that must fail

test('attack: a stranger reads other people\'s profiles', async () => {
  const s = as(STRANGER);
  await assertFails(getDoc(doc(s, `users/${TENANT}`)));
  await assertFails(getDoc(doc(s, `users/${OWNER}`)));
  await assertFails(getDocs(collection(s, 'users')));
});

test('attack: another owner reads a tenant who is not theirs', async () => {
  await assertFails(getDoc(doc(as(OWNER2), `users/${TENANT}`)));
});

test('attack: listing all rooms, or someone else\'s rooms', async () => {
  const s = as(STRANGER);
  await assertFails(getDocs(collection(s, 'rooms')));
  await assertFails(getDocs(query(collection(s, 'rooms'), where('ownerId', '==', OWNER))));
});

test('attack: joining a room without approval', async () => {
  const s = as(STRANGER);
  await assertFails(updateDoc(doc(s, `users/${STRANGER}`), { roomId: R1 }));
  await assertFails(setDoc(doc(s, `users/${STRANGER}`), { roomId: R1 }, { merge: true }));
  await assertFails(updateDoc(doc(s, `rooms/${R1}`), { tenants: [TENANT, STRANGER], currentPeople: 2 }));
  // a brand-new account cannot start inside a room either
  await assertFails(setDoc(doc(as('new'), 'users/new'), { name: 'x', roomId: R1 }));
});

test('attack: owner pulls someone into a room without a request', async () => {
  const o = as(OWNER);
  await assertFails(runTransaction(o, async (tx) => {
    tx.update(doc(o, `users/${STRANGER}`), { roomId: R1 });
    tx.update(doc(o, `rooms/${R1}`), { tenants: [TENANT, STRANGER], currentPeople: 2 });
  }));
});

test('attack: owner of another room accepts a request to R1', async () => {
  await setDoc(doc(as(STRANGER), `room_requests/${R1}_${STRANGER}`), { roomId: R1, tenantId: STRANGER, status: 'pending', timestamp: 1 });
  const o2 = as(OWNER2);
  await assertFails(updateDoc(doc(o2, `room_requests/${R1}_${STRANGER}`), { status: 'accepted', decidedAt: 1 }));
  await assertFails(getDocs(query(collection(o2, 'room_requests'), where('roomId', '==', R1))));
});

test('attack: forged join requests', async () => {
  const s = as(STRANGER);
  await assertFails(setDoc(doc(s, `room_requests/${R1}_${OWNER2}`), { roomId: R1, tenantId: OWNER2, status: 'pending' }));
  await assertFails(setDoc(doc(s, 'room_requests/random'), { roomId: R1, tenantId: STRANGER, status: 'pending' }));
  await assertFails(setDoc(doc(s, `room_requests/${R1}_${STRANGER}`), { roomId: R1, tenantId: STRANGER, status: 'accepted' }));
  // a tenant already in a room cannot ask for another one
  await assertFails(setDoc(doc(as(TENANT), `room_requests/${R2}_${TENANT}`), { roomId: R2, tenantId: TENANT, status: 'pending' }));
});

test('attack: request to a full room', async () => {
  await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), `rooms/${R2}`), { tenants: ['x'], currentPeople: 1 }));
  await assertFails(setDoc(doc(as(STRANGER), `room_requests/${R2}_${STRANGER}`), { roomId: R2, tenantId: STRANGER, status: 'pending' }));
});

test('attack: tenant marks a bill paid or changes the amount', async () => {
  const t = as(TENANT);
  await assertFails(updateDoc(doc(t, 'bills_final/B1'), { status: 'paid', paidAt: 1 }));
  await assertFails(updateDoc(doc(t, 'bills_final/B1'), { total: 1 }));
  await assertFails(updateDoc(doc(t, 'bills_final/B1'), { status: 'reported', reportedAt: 1, total: 1 }));
  await assertFails(addDoc(collection(t, 'bills_final'), { roomId: R1, status: 'paid', total: 0 }));
  await assertFails(deleteDoc(doc(t, 'bills_final/B1')));
});

test('attack: outsiders read bills, readings, chat, issues and ID cards', async () => {
  for (const uid of [STRANGER, OWNER2]) {
    const db = as(uid);
    await assertFails(getDoc(doc(db, 'bills_final/B1')));
    await assertFails(getDocs(query(collection(db, 'bills_final'), where('roomId', '==', R1))));
    await assertFails(getDocs(query(collection(db, 'bills'), where('roomId', '==', R1))));
    await assertFails(getDoc(doc(db, `tenant_forms/${TENANT}`)));
    await assertFails(getDocs(query(collection(db, 'tenant_forms'), where('roomId', '==', R1))));
    await assertFails(getDoc(doc(db, 'tenant_reports/I1')));
    await assertFails(getDocs(collection(db, `messages/${R1}/chat`)));
    await assertFails(addDoc(collection(db, `messages/${R1}/chat`), { senderId: uid, content: 'spam', timestamp: 1 }));
    await assertFails(getDocs(query(collection(db, 'announcements'), where('roomId', '==', R1))));
  }
  await assertFails(getDocs(collection(as(STRANGER), 'bills_final')));
});

test('attack: other owner writes into R1', async () => {
  const o2 = as(OWNER2);
  await assertFails(addDoc(collection(o2, 'bills_final'), { roomId: R1, status: 'unpaid', total: 9 }));
  await assertFails(updateDoc(doc(o2, 'bills_final/B1'), { status: 'paid' }));
  await assertFails(deleteDoc(doc(o2, `rooms/${R1}`)));
  await assertFails(updateDoc(doc(o2, `users/${TENANT}`), { roomId: '' }));
  await assertFails(addDoc(collection(o2, 'announcements'), { ownerId: OWNER2, roomId: R1, message: 'x' }));
});

test('attack: owner moves a bill to another room or hands the room away', async () => {
  const o = as(OWNER);
  await assertFails(updateDoc(doc(o, 'bills_final/B1'), { roomId: R2 }));
  await assertFails(updateDoc(doc(o, `rooms/${R1}`), { ownerId: OWNER2 }));
  await assertFails(updateDoc(doc(o, `rooms/${R1}`), { tenants: [TENANT], currentPeople: 5 }));
  await assertFails(updateDoc(doc(o, `rooms/${R1}`), { maxPeople: 0 }));
});

test('attack: tenant-only abuses', async () => {
  const t = as(TENANT);
  await assertFails(setDoc(doc(as(STRANGER), 'rooms/HACKROOM'), { ownerId: STRANGER, maxPeople: 1, tenants: [], currentPeople: 0 }));
  await assertFails(addDoc(collection(t, 'tenant_reports'), { uid: TENANT, roomId: R2, status: 'pending' }));
  await assertFails(addDoc(collection(t, 'tenant_reports'), { uid: STRANGER, roomId: R1, status: 'pending' }));
  await assertFails(updateDoc(doc(t, 'tenant_reports/I1'), { status: 'done' }));
  await assertFails(addDoc(collection(t, `messages/${R1}/chat`), { senderId: OWNER, content: 'giả chủ trọ', timestamp: 1 }));
  await assertFails(setDoc(doc(t, `tenant_forms/${STRANGER}`), { uid: STRANGER, roomId: R1 }));
  await assertFails(updateDoc(doc(t, `rooms/${R1}`), { tenants: [], currentPeople: 0, price: 1 }));
  await assertFails(addDoc(collection(t, 'announcements'), { ownerId: TENANT, roomId: R1, message: 'x' }));
});

test('attack: signed-out access and unknown collections', async () => {
  const anon = env.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(anon, `rooms/${R1}`)));
  await assertFails(getDoc(doc(anon, `users/${OWNER}`)));
  await assertFails(setDoc(doc(as(OWNER), 'secrets/x'), { a: 1 }));
});
