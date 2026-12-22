import config from '../../config';

Component({
  properties: {
    show: {
      type: Boolean,
      value: false,
    },
    ticket: {
      type: Object,
      value: null,
    },
    isNew: {
      type: Boolean,
      value: false,
    },
  },

  data: {
    appName: (config.text && config.text.app_name) || '笃行猫谱',
    saving: false,
  },

  methods: {
    onClose() {
      this.triggerEvent('close');
    },

    noop() {},

    async saveTicketImage() {
      const ticket = this.data.ticket;
      if (!ticket || this.data.saving) return;
      this.setData({ saving: true });
      wx.showLoading({ title: '生成票根中...', mask: true });

      try {
        const res = await new Promise((resolve) => {
          this.createSelectorQuery()
            .select('#ticketCanvas')
            .fields({ node: true, size: true })
            .exec(resolve);
        });
        const canvas = res && res[0] && res[0].node;
        if (!canvas) throw new Error('画布初始化失败');

        const dpr = 2;
        const W = 340;
        const H = 520;
        canvas.width = W * dpr;
        canvas.height = H * dpr;
        const ctx = canvas.getContext('2d');
        ctx.scale(dpr, dpr);

        // 奶油外背景
        ctx.fillStyle = '#FAF6F0';
        ctx.fillRect(0, 0, W, H);

        // 票根主卡片
        const drawRoundedRect = (x, y, w, h, r) => {
          ctx.beginPath();
          ctx.moveTo(x + r, y);
          ctx.arcTo(x + w, y, x + w, y + h, r);
          ctx.arcTo(x + w, y + h, x, y + h, r);
          ctx.arcTo(x, y + h, x, y, r);
          ctx.arcTo(x, y, x + w, y, r);
          ctx.closePath();
        };

        drawRoundedRect(20, 20, W - 40, H - 40, 22);
        ctx.fillStyle = '#FFFFFF';
        ctx.fill();
        ctx.strokeStyle = '#EADCCB';
        ctx.lineWidth = 1.5;
        ctx.stroke();

        // 顶部柔和杏仁条
        ctx.save();
        drawRoundedRect(20, 20, W - 40, 46, 22);
        ctx.clip();
        ctx.fillStyle = '#FFF4E6';
        ctx.fillRect(20, 20, W - 40, 46);
        ctx.restore();

        ctx.fillStyle = '#7C4D25';
        ctx.font = 'bold 12px sans-serif';
        ctx.fillText('FIRST MEET TICKET · 初见纪念票根', 38, 48);

        // 头像圆图
        const drawFallbackAvatar = () => {
          ctx.beginPath();
          ctx.arc(W / 2, 152, 62, 0, Math.PI * 2);
          ctx.fillStyle = '#F6EBDD';
          ctx.fill();
          ctx.fillStyle = '#945D29';
          ctx.font = 'bold 28px sans-serif';
          ctx.textAlign = 'center';
          ctx.fillText('🐱', W / 2, 162);
          ctx.textAlign = 'left';
        };

        if (ticket.avatar) {
          await new Promise((resolve) => {
            const img = canvas.createImage();
            img.onload = () => {
              ctx.save();
              ctx.beginPath();
              ctx.arc(W / 2, 152, 62, 0, Math.PI * 2);
              ctx.clip();
              const s = Math.max(124 / img.width, 124 / img.height);
              const dw = img.width * s;
              const dh = img.height * s;
              ctx.drawImage(img, W / 2 - dw / 2, 152 - dh / 2, dw, dh);
              ctx.restore();
              ctx.beginPath();
              ctx.arc(W / 2, 152, 62, 0, Math.PI * 2);
              ctx.strokeStyle = '#F3DFC8';
              ctx.lineWidth = 4;
              ctx.stroke();
              resolve();
            };
            img.onerror = () => {
              drawFallbackAvatar();
              resolve();
            };
            img.src = ticket.avatar;
          });
        } else {
          drawFallbackAvatar();
        }

        // 猫咪名称与序号
        ctx.textAlign = 'center';
        ctx.fillStyle = '#3D312A';
        ctx.font = 'bold 24px sans-serif';
        ctx.fillText(ticket.catName || '校园小猫', W / 2, 248);

        ctx.fillStyle = '#7C4D25';
        ctx.font = 'bold 14px sans-serif';
        ctx.fillText(`你是全校第 ${ticket.serialNo || 1} 位记录它的猫友`, W / 2, 276);

        ctx.fillStyle = '#8E7D70';
        ctx.font = '12px sans-serif';
        ctx.fillText(ticket.character || '校园自由居民', W / 2, 300);

        // 虚线撕票线 + 左右半圆缺口
        ctx.save();
        ctx.setLineDash([6, 5]);
        ctx.strokeStyle = '#E6D6C3';
        ctx.lineWidth = 1.5;
        ctx.beginPath();
        ctx.moveTo(36, 336);
        ctx.lineTo(W - 36, 336);
        ctx.stroke();
        ctx.restore();

        ctx.fillStyle = '#FAF6F0';
        ctx.beginPath();
        ctx.arc(20, 336, 12, 0, Math.PI * 2);
        ctx.fill();
        ctx.beginPath();
        ctx.arc(W - 20, 336, 12, 0, Math.PI * 2);
        ctx.fill();

        // 底部票据信息
        ctx.textAlign = 'left';
        ctx.fillStyle = '#A09285';
        ctx.font = '11px sans-serif';
        ctx.fillText('相遇日期', 42, 368);
        ctx.fillText('相遇地点', 180, 368);

        ctx.fillStyle = '#3D312A';
        ctx.font = 'bold 14px sans-serif';
        ctx.fillText(ticket.meetDate || '-', 42, 390);
        ctx.fillText((ticket.spot || '校园里').slice(0, 10), 180, 390);

        ctx.fillStyle = '#8E7463';
        ctx.font = '12px sans-serif';
        ctx.fillText(`“${ticket.quote || '今天份的好运，是被小猫允许靠近'}”`, 42, 434);

        ctx.fillStyle = '#C6AE94';
        ctx.font = 'bold 13px monospace';
        ctx.fillText(`${ticket.serialText || 'NO.0001'}  ·  ${this.data.appName}`, 42, 474);

        const tempRes = await new Promise((resolve, reject) => {
          wx.canvasToTempFilePath({
            canvas,
            destWidth: W * dpr,
            destHeight: H * dpr,
            success: resolve,
            fail: reject,
          });
        });

        await new Promise((resolve, reject) => {
          wx.saveImageToPhotosAlbum({
            filePath: tempRes.tempFilePath,
            success: resolve,
            fail: reject,
          });
        });

        wx.hideLoading();
        wx.showToast({ title: '票根已存到相册 🎫', icon: 'none' });
      } catch (err) {
        wx.hideLoading();
        console.warn('saveTicketImage error:', err);
        wx.showToast({ title: '保存失败，请检查相册权限', icon: 'none' });
      } finally {
        this.setData({ saving: false });
      }
    },
  },
});
