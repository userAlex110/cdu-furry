// 第一版三大核心体验数据层（本地优先 + 离线 Demo 预设 + 可选云端同步）
// 1. 30 分钟实时偶遇 & 防喂撑今日饱腹度
// 2. 交互式撸猫安全热力图（5 个部位爽区/雷区投票）
// 3. 初见纪念票根（首次记录/打卡某只猫解锁专属序号票根）

import { isDemoMode } from './demo';

const STORAGE_KEYS = {
  LIVE: 'v1_cat_live_status_v1',
  HEATMAP: 'v1_petting_heatmap_v1',
  TICKETS: 'v1_first_meet_tickets_v1',
};

const FEED_DAILY_TARGET = 3; // 每天投喂 3 次视为“干饭达标”
const LIVE_WINDOW_MS = 30 * 60 * 1000; // 30 分钟内算“刚偶遇”

const ENCOUNTER_MOODS = [
  { key: 'sun', emoji: '☀️', label: '正在晒太阳' },
  { key: 'sleep', emoji: '💤', label: '睡大觉勿扰' },
  { key: 'walk', emoji: '🐾', label: '巡逻散步中' },
  { key: 'eat', emoji: '🥣', label: '正在干饭' },
];

const PETTING_ZONES = [
  { key: 'head', name: '头顶', x: 30, y: 24 },
  { key: 'chin', name: '下巴', x: 22, y: 46 },
  { key: 'back', name: '后背', x: 54, y: 38 },
  { key: 'belly', name: '肚皮', x: 54, y: 66 },
  { key: 'tail', name: '尾巴', x: 82, y: 34 },
];

function getTodayStr() {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

function formatAgo(ts) {
  if (!ts) return '';
  const diffMin = Math.max(0, Math.floor((Date.now() - ts) / 60000));
  if (diffMin < 1) return '刚刚';
  if (diffMin < 60) return `${diffMin}分钟前`;
  const diffHour = Math.floor(diffMin / 60);
  if (diffHour < 24) return `${diffHour}小时前`;
  return `${Math.floor(diffHour / 24)}天前`;
}

function readMap(key) {
  try {
    return wx.getStorageSync(key) || {};
  } catch (e) {
    return {};
  }
}

function writeMap(key, val) {
  try {
    wx.setStorageSync(key, val);
  } catch (e) {
    console.warn('[v1Experience] storage write failed:', e);
  }
}

// ==================== 1. 偶遇 & 防喂撑饱腹度 ====================

function getDemoLiveSeed(catId) {
  const now = Date.now();
  const today = getTodayStr();
  const seeds = {
    'demo-cat-1': {
      date: today,
      feedCount: 2,
      lastFeedAt: now - 48 * 60000,
      encounterAt: now - 11 * 60000,
      moodKey: 'sun',
      moodText: '☀️ 正在晒太阳',
      spot: '北门花坛',
    },
    'demo-cat-2': {
      date: today,
      feedCount: 3,
      lastFeedAt: now - 18 * 60000,
      encounterAt: now - 22 * 60000,
      moodKey: 'sleep',
      moodText: '💤 睡大觉勿扰',
      spot: '法学院草坪',
    },
    'demo-cat-4': {
      date: today,
      feedCount: 1,
      lastFeedAt: now - 95 * 60000,
      encounterAt: now - 6 * 60000,
      moodKey: 'walk',
      moodText: '🐾 巡逻散步中',
      spot: '图书馆广场',
    },
    'demo-cat-5': {
      date: today,
      feedCount: 3,
      lastFeedAt: now - 35 * 60000,
      encounterAt: now - 40 * 60000,
      moodKey: 'eat',
      moodText: '🥣 正在干饭',
      spot: '英东体育场',
    },
  };
  return seeds[catId] || null;
}

function normalizeLiveStatus(raw) {
  const today = getTodayStr();
  const data = raw || {};
  const isToday = data.date === today;
  const feedCount = isToday ? (data.feedCount || 0) : 0;
  const feedTarget = FEED_DAILY_TARGET;
  const feedPercent = Math.min(100, Math.round((feedCount / feedTarget) * 100));
  const isFull = feedCount >= feedTarget;

  const encounterAt = data.encounterAt || 0;
  const isLive = encounterAt > 0 && (Date.now() - encounterAt) <= LIVE_WINDOW_MS;
  const encounterAgo = encounterAt ? formatAgo(encounterAt) : '';
  const lastFeedAgo = isToday && data.lastFeedAt ? formatAgo(data.lastFeedAt) : '';

  let feedHint = '今天还没人记录投喂，可以适当加餐';
  if (isFull) {
    feedHint = '今日干饭已达标，摸摸头就好，别喂撑啦';
  } else if (feedCount > 0) {
    feedHint = `今日已投喂 ${feedCount}/${feedTarget} 次，${lastFeedAgo ? lastFeedAgo + '刚吃过' : '胃口不错'}`;
  }

  return {
    date: today,
    feedCount,
    feedTarget,
    feedPercent,
    isFull,
    feedHint,
    lastFeedAt: isToday ? (data.lastFeedAt || 0) : 0,
    lastFeedAgo,
    encounterAt,
    isLive,
    encounterAgo,
    moodKey: data.moodKey || '',
    moodText: data.moodText || '',
    spot: data.spot || '',
  };
}

function getCatLiveStatus(catId) {
  if (!catId) return normalizeLiveStatus(null);
  const store = readMap(STORAGE_KEYS.LIVE);
  let raw = store[catId];
  if (!raw && isDemoMode()) {
    raw = getDemoLiveSeed(catId);
    if (raw) {
      store[catId] = raw;
      writeMap(STORAGE_KEYS.LIVE, store);
    }
  }
  return normalizeLiveStatus(raw);
}

function recordEncounter(catId, moodKey, spot) {
  if (!catId) return null;
  const mood = ENCOUNTER_MOODS.find(m => m.key === moodKey) || ENCOUNTER_MOODS[0];
  const store = readMap(STORAGE_KEYS.LIVE);
  const prev = store[catId] || (isDemoMode() ? getDemoLiveSeed(catId) : null) || {};
  const today = getTodayStr();
  const next = {
    ...prev,
    date: prev.date === today ? today : today,
    feedCount: prev.date === today ? (prev.feedCount || 0) : 0,
    lastFeedAt: prev.date === today ? (prev.lastFeedAt || 0) : 0,
    encounterAt: Date.now(),
    moodKey: mood.key,
    moodText: `${mood.emoji} ${mood.label}`,
    spot: spot || prev.spot || '校园里',
  };
  store[catId] = next;
  writeMap(STORAGE_KEYS.LIVE, store);
  return normalizeLiveStatus(next);
}

function recordFeeding(catId, spot) {
  if (!catId) return null;
  const store = readMap(STORAGE_KEYS.LIVE);
  const prev = store[catId] || (isDemoMode() ? getDemoLiveSeed(catId) : null) || {};
  const today = getTodayStr();
  const prevCount = prev.date === today ? (prev.feedCount || 0) : 0;
  const next = {
    ...prev,
    date: today,
    feedCount: Math.min(6, prevCount + 1),
    lastFeedAt: Date.now(),
    encounterAt: Date.now(),
    moodKey: 'eat',
    moodText: '🥣 刚吃过小零食',
    spot: spot || prev.spot || '校园里',
  };
  store[catId] = next;
  writeMap(STORAGE_KEYS.LIVE, store);
  return normalizeLiveStatus(next);
}

// ==================== 2. 交互式撸猫安全热力图 ====================

function getDemoHeatmapSeed(catId) {
  const presets = {
    'demo-cat-1': {
      head: { safe: 18, danger: 1 },
      chin: { safe: 27, danger: 1 },
      back: { safe: 14, danger: 4 },
      belly: { safe: 3, danger: 19 },
      tail: { safe: 2, danger: 11 },
    },
    'demo-cat-2': {
      head: { safe: 15, danger: 2 },
      chin: { safe: 12, danger: 3 },
      back: { safe: 9, danger: 7 },
      belly: { safe: 1, danger: 14 },
      tail: { safe: 2, danger: 13 },
    },
    'demo-cat-3': {
      head: { safe: 8, danger: 6 },
      chin: { safe: 11, danger: 4 },
      back: { safe: 5, danger: 8 },
      belly: { safe: 1, danger: 18 },
      tail: { safe: 1, danger: 15 },
    },
    'demo-cat-4': {
      head: { safe: 24, danger: 1 },
      chin: { safe: 30, danger: 0 },
      back: { safe: 21, danger: 2 },
      belly: { safe: 10, danger: 8 },
      tail: { safe: 6, danger: 9 },
    },
  };
  if (presets[catId]) return { counts: presets[catId], myVotes: {} };

  // 其他猫咪默认温和示例种子，保证新猫也有可玩参考
  const hash = String(catId || '').split('').reduce((acc, ch) => acc + ch.charCodeAt(0), 0);
  return {
    counts: {
      head: { safe: 9 + (hash % 7), danger: 1 },
      chin: { safe: 12 + (hash % 9), danger: 1 },
      back: { safe: 7 + (hash % 5), danger: 3 },
      belly: { safe: 2, danger: 9 + (hash % 6) },
      tail: { safe: 2, danger: 7 + (hash % 5) },
    },
    myVotes: {},
  };
}

function buildHeatmapView(record) {
  const counts = (record && record.counts) || {};
  const myVotes = (record && record.myVotes) || {};

  let bestSafe = null;
  let worstDanger = null;

  const zones = PETTING_ZONES.map((z) => {
    const c = counts[z.key] || { safe: 0, danger: 0 };
    const safe = c.safe || 0;
    const danger = c.danger || 0;
    const total = safe + danger;
    const safePct = total > 0 ? Math.round((safe / total) * 100) : 0;
    const dangerPct = total > 0 ? 100 - safePct : 0;

    let level = 'neutral';
    let levelLabel = '待探索';
    let tip = '还没有猫友投票，快来分享手感';
    if (total > 0) {
      if (safePct >= 65) {
        level = 'safe';
        levelLabel = '爽区';
        tip = `${safePct}% 猫友觉得这里很享受，放心轻摸`;
      } else if (dangerPct >= 60) {
        level = 'danger';
        levelLabel = '雷区';
        tip = `${dangerPct}% 猫友警告容易挨抓/轻啃，谨慎下手`;
      } else {
        level = 'caution';
        levelLabel = '看心情';
        tip = `好评 ${safePct}%，建议先试探两下再继续`;
      }
    }

    if (total >= 2 && safePct >= 65 && (!bestSafe || safePct > bestSafe.safePct)) {
      bestSafe = { name: z.name, safePct };
    }
    if (total >= 2 && dangerPct >= 60 && (!worstDanger || dangerPct > worstDanger.dangerPct)) {
      worstDanger = { name: z.name, dangerPct };
    }

    return {
      ...z,
      safe,
      danger,
      total,
      safePct,
      dangerPct,
      level,
      levelLabel,
      tip,
      myVote: myVotes[z.key] || '',
    };
  });

  const parts = [];
  if (bestSafe) parts.push(`${bestSafe.name} ${bestSafe.safePct}% 爽区`);
  if (worstDanger) parts.push(`${worstDanger.name} ${worstDanger.dangerPct}% 雷区`);
  const summaryText = parts.length > 0 ? parts.join(' · ') : '点点猫咪身体，一起画出撸猫攻略';

  return { zones, summaryText };
}

function getPettingHeatmap(catId) {
  if (!catId) return buildHeatmapView(null);
  const store = readMap(STORAGE_KEYS.HEATMAP);
  let record = store[catId];
  if (!record) {
    record = getDemoHeatmapSeed(catId);
    store[catId] = record;
    writeMap(STORAGE_KEYS.HEATMAP, store);
  }
  return buildHeatmapView(record);
}

function votePettingZone(catId, zoneKey, voteType) {
  if (!catId || !zoneKey || (voteType !== 'safe' && voteType !== 'danger')) return null;
  const store = readMap(STORAGE_KEYS.HEATMAP);
  const record = store[catId] || getDemoHeatmapSeed(catId);
  if (!record.counts) record.counts = {};
  if (!record.myVotes) record.myVotes = {};
  if (!record.counts[zoneKey]) record.counts[zoneKey] = { safe: 0, danger: 0 };

  const prevVote = record.myVotes[zoneKey];
  if (prevVote === voteType) {
    // 再次点击取消投票
    record.counts[zoneKey][voteType] = Math.max(0, (record.counts[zoneKey][voteType] || 0) - 1);
    delete record.myVotes[zoneKey];
  } else {
    if (prevVote) {
      record.counts[zoneKey][prevVote] = Math.max(0, (record.counts[zoneKey][prevVote] || 0) - 1);
    }
    record.counts[zoneKey][voteType] = (record.counts[zoneKey][voteType] || 0) + 1;
    record.myVotes[zoneKey] = voteType;
  }

  store[catId] = record;
  writeMap(STORAGE_KEYS.HEATMAP, store);
  return buildHeatmapView(record);
}

// ==================== 3. 初见纪念票根 ====================

function computeCollectorRank(cat) {
  const base = Number((cat && cat.popularity) || 0) + Number((cat && cat.photo_count_total) || 0);
  if (base > 5) return Math.min(999, Math.max(12, Math.floor(base / 2) + 7));
  const idStr = String((cat && (cat._id || cat.cat_id || cat.name)) || 'cat');
  const hash = idStr.split('').reduce((acc, ch) => acc + ch.charCodeAt(0), 0);
  return 18 + (hash % 75);
}

function getAllFirstMeetTickets() {
  const store = readMap(STORAGE_KEYS.TICKETS);
  if (Object.keys(store).length === 0 && isDemoMode()) {
    const seed = {
      'demo-cat-1': {
        catId: 'demo-cat-1',
        catName: '大橘',
        avatar: '/images/markers/orange.jpg',
        spot: '南校园 · 北门花坛',
        character: '亲人 · 喜欢晒太阳',
        meetDate: getTodayStr(),
        serialNo: 47,
        serialText: 'NO.0047',
        quote: '阳光刚好，毛茸茸的相遇值得珍藏',
        createdAt: Date.now() - 3600000 * 5,
      },
      'demo-cat-4': {
        catId: 'demo-cat-4',
        catName: '小白',
        avatar: '/images/markers/white.jpg',
        spot: '南校园 · 图书馆广场',
        character: '粘人 · 喜欢蹭人',
        meetDate: getTodayStr(),
        serialNo: 63,
        serialText: 'NO.0063',
        quote: '在校园的转角，收获一声软绵绵的喵',
        createdAt: Date.now() - 3600000 * 24,
      },
    };
    writeMap(STORAGE_KEYS.TICKETS, seed);
    return Object.values(seed).sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
  }
  return Object.values(store).sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
}

function getFirstMeetTicket(catId) {
  if (!catId) return null;
  getAllFirstMeetTickets();
  const store = readMap(STORAGE_KEYS.TICKETS);
  return store[catId] || null;
}

function unlockFirstMeetTicket(cat, extra = {}) {
  const catId = cat && (cat._id || cat.cat_id);
  if (!catId) return { isNew: false, ticket: null };
  getAllFirstMeetTickets();
  const store = readMap(STORAGE_KEYS.TICKETS);
  if (store[catId]) {
    return { isNew: false, ticket: store[catId] };
  }

  const serialNo = computeCollectorRank(cat);
  const serialText = `NO.${String(serialNo).padStart(4, '0')}`;
  const spot = extra.spot || [cat.campus, cat.area].filter(Boolean).join(' · ') || '校园偶遇';
  const avatar = extra.avatar
    || (cat.avatar && (cat.avatar.photo_compressed || cat.avatar.photo_id))
    || (cat.photo && Array.isArray(cat.photo) && cat.photo[0] && (cat.photo[0].photo_compressed || cat.photo[0].photo_id))
    || '/pages/public/images/info/default_avatar.png';
  const charList = [];
  if (cat.character) charList.push(cat.character);
  else if (cat.characteristics) charList.push(Array.isArray(cat.characteristics) ? cat.characteristics.slice(0, 2).join(' · ') : String(cat.characteristics));
  if (cat.habit) charList.push(cat.habit);

  const quotes = [
    '阳光刚好，毛茸茸的相遇值得珍藏',
    '在校园的转角，收获一声软绵绵的喵',
    '今天份的好运，是被小猫允许靠近',
    '镜头定格的不只是小猫，还有此刻的微风',
  ];

  const ticket = {
    catId,
    catName: cat.name || '神秘小猫',
    avatar,
    spot,
    character: charList.join(' · ') || '校园自由居民',
    meetDate: getTodayStr(),
    serialNo,
    serialText,
    quote: quotes[serialNo % quotes.length],
    createdAt: Date.now(),
  };

  store[catId] = ticket;
  writeMap(STORAGE_KEYS.TICKETS, store);
  return { isNew: true, ticket };
}

module.exports = {
  ENCOUNTER_MOODS,
  FEED_DAILY_TARGET,
  getCatLiveStatus,
  recordEncounter,
  recordFeeding,
  getPettingHeatmap,
  votePettingZone,
  getAllFirstMeetTickets,
  getFirstMeetTicket,
  unlockFirstMeetTicket,
};
