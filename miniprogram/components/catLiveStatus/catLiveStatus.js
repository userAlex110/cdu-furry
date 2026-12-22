import {
  ENCOUNTER_MOODS,
  getCatLiveStatus,
  recordEncounter,
  recordFeeding,
} from '../../utils/v1Experience';

Component({
  properties: {
    catId: {
      type: String,
      value: '',
      observer() {
        this.refresh();
      },
    },
    spot: {
      type: String,
      value: '',
    },
    compact: {
      type: Boolean,
      value: false,
    },
  },

  data: {
    status: {},
    moods: ENCOUNTER_MOODS,
    showMoodPicker: false,
  },

  lifetimes: {
    attached() {
      this.refresh();
    },
  },

  methods: {
    refresh() {
      if (!this.data.catId) return;
      const status = getCatLiveStatus(this.data.catId);
      this.setData({ status });
    },

    toggleMoodPicker() {
      this.setData({ showMoodPicker: !this.data.showMoodPicker });
    },

    onPickMood(e) {
      const moodKey = e.currentTarget.dataset.key;
      const status = recordEncounter(this.data.catId, moodKey, this.data.spot);
      if (!status) return;
      this.setData({ status, showMoodPicker: false });
      wx.showToast({ title: '已记录偶遇 ✨', icon: 'none' });
      this.triggerEvent('change', { catId: this.data.catId, status });
    },

    onFeedTap() {
      const current = this.data.status || {};
      if (current.isFull) {
        wx.showModal({
          title: '今天已经吃饱啦',
          content: '小猫今天已经达到干饭目标，过量投喂容易肠胃不适。确定还要记录一次投喂吗？',
          confirmText: '仍要记录',
          cancelText: '摸摸就好',
          success: (res) => {
            if (res.confirm) this._doFeed();
          },
        });
        return;
      }
      this._doFeed();
    },

    _doFeed() {
      const status = recordFeeding(this.data.catId, this.data.spot);
      if (!status) return;
      this.setData({ status, showMoodPicker: false });
      wx.showToast({
        title: status.isFull ? '干饭达标啦 🍚' : '已记录投喂 🥣',
        icon: 'none',
      });
      this.triggerEvent('change', { catId: this.data.catId, status });
    },
  },
});
