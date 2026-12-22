import { getPettingHeatmap, votePettingZone } from '../../utils/v1Experience';

// 奶油手绘风猫咪侧影 SVG（本地 data URI，高清不依赖外链）
const CAT_SVG = [
  '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 360 220">',
  '<ellipse cx="186" cy="196" rx="126" ry="12" fill="#F2E8DC"/>',
  '<path d="M276 138 C312 132, 330 98, 316 70 C306 50, 286 58, 294 74 C300 88, 288 112, 266 118" fill="none" stroke="#DFC8B0" stroke-width="18" stroke-linecap="round"/>',
  '<path d="M276 138 C312 132, 330 98, 316 70 C306 50, 286 58, 294 74 C300 88, 288 112, 266 118" fill="none" stroke="#C5A88C" stroke-width="2.5" stroke-linecap="round"/>',
  '<path d="M126 116 C142 94, 212 88, 254 106 C280 118, 286 154, 268 176 C254 192, 240 194, 232 194 L224 194 C218 194, 216 184, 218 174 C198 178, 168 178, 148 172 C148 184, 146 194, 138 194 L126 194 C116 194, 114 176, 118 158 C110 144, 114 128, 126 116 Z" fill="#F6EBDD" stroke="#C5A88C" stroke-width="2.5" stroke-linejoin="round"/>',
  '<path d="M156 158 C178 168, 206 168, 224 156" fill="none" stroke="#E7D3BC" stroke-width="6" stroke-linecap="round"/>',
  '<path d="M84 52 L96 24 L116 44 Z" fill="#F6EBDD" stroke="#C5A88C" stroke-width="2.5" stroke-linejoin="round"/>',
  '<path d="M122 44 L142 26 L146 58 Z" fill="#F6EBDD" stroke="#C5A88C" stroke-width="2.5" stroke-linejoin="round"/>',
  '<path d="M92 47 L99 32 L110 44 Z" fill="#F3D6C7"/>',
  '<circle cx="112" cy="84" r="42" fill="#F6EBDD" stroke="#C5A88C" stroke-width="2.5"/>',
  '<ellipse cx="96" cy="82" rx="4" ry="5" fill="#5D4334"/>',
  '<ellipse cx="122" cy="82" rx="4" ry="5" fill="#5D4334"/>',
  '<ellipse cx="86" cy="92" rx="6" ry="3.5" fill="#F3C9BE" opacity="0.7"/>',
  '<ellipse cx="132" cy="92" rx="6" ry="3.5" fill="#F3C9BE" opacity="0.7"/>',
  '<path d="M105 91 Q109 95 113 91" fill="none" stroke="#7C5C49" stroke-width="2.2" stroke-linecap="round"/>',
  '<path d="M109 93 Q104 99 99 96 M109 93 Q114 99 119 96" fill="none" stroke="#7C5C49" stroke-width="2" stroke-linecap="round"/>',
  '<path d="M74 88 L56 85 M74 95 L58 98 M142 88 L158 85 M142 95 L156 98" stroke="#C5A88C" stroke-width="2" stroke-linecap="round"/>',
  '</svg>',
].join('');

const CAT_SVG_URL = 'data:image/svg+xml;utf8,' + encodeURIComponent(CAT_SVG);

Component({
  properties: {
    catId: {
      type: String,
      value: '',
      observer() {
        this.refresh();
      },
    },
    catName: {
      type: String,
      value: '猫猫',
    },
    tutorialText: {
      type: String,
      value: '',
    },
  },

  data: {
    catSvgUrl: CAT_SVG_URL,
    zones: [],
    summaryText: '',
    selectedKey: 'chin',
    selectedZone: null,
  },

  lifetimes: {
    attached() {
      this.refresh();
    },
  },

  methods: {
    refresh() {
      if (!this.data.catId) return;
      const { zones, summaryText } = getPettingHeatmap(this.data.catId);
      const selectedKey = this.data.selectedKey || 'chin';
      const selectedZone = zones.find(z => z.key === selectedKey) || zones[0] || null;
      this.setData({ zones, summaryText, selectedKey, selectedZone });
    },

    onSelectZone(e) {
      const key = e.currentTarget.dataset.key;
      const selectedZone = (this.data.zones || []).find(z => z.key === key) || null;
      this.setData({ selectedKey: key, selectedZone });
    },

    onVote(e) {
      const voteType = e.currentTarget.dataset.type;
      const key = this.data.selectedKey;
      if (!this.data.catId || !key) return;
      const result = votePettingZone(this.data.catId, key, voteType);
      if (!result) return;
      const selectedZone = result.zones.find(z => z.key === key) || null;
      this.setData({
        zones: result.zones,
        summaryText: result.summaryText,
        selectedZone,
      });
      wx.showToast({
        title: voteType === 'safe' ? '已标记为爽区 😊' : '已标记为雷区 😾',
        icon: 'none',
      });
    },
  },
});
