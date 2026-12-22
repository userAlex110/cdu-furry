import { getGlobalSettings, getCurrentPath } from "../utils/page";
import { sleep } from "../utils/utils";
import { checkCanFullTabBar, checkCanUseMap } from "../utils/user";
import config from "../config";
import tab from "./tab";

const MINIMAL_TAB_ORDER = ['genealogy', 'map', 'recognize', 'info'];

function getTabBarList() {
  if (config.minimal_mode) {
    return MINIMAL_TAB_ORDER.map(key => tab[key]).filter(Boolean);
  }
  var list = [];
  for (var key in tab) {
    if (tab[key].isNavigate) continue;
    list.push(tab[key]);
  }
  return list;
}

function isTabPath(path) {
  for (var key in tab) {
    if (tab[key]["pagePath"] === path) {
      return true;
    }
  }
  return false;
}

Component({
  data: {
    list: getTabBarList(),
    activePath: null,
    color: '#A89A8E',
    selectedColor: '#7C4D25',
    showTabBar: true
  },
  async created() {
    if (config.minimal_mode) {
      const minimalList = getTabBarList();
      this.setData({
        list: minimalList,
        showTabBar: true,
      });
      wx.setStorageSync('tabBarOrder', MINIMAL_TAB_ORDER);
      return;
    }

    const currentPath = getCurrentPath();
    if (!currentPath) {
      await sleep(100);
    }
    const settings = await this.getSettings();
    if (!settings) {
      console.log("no settings (demo/offline mode), using default tabs");
      const defaultList = getTabBarList();
      this.setData({
        list: defaultList,
        showTabBar: true,
      });
      wx.setStorageSync('tabBarOrder', Object.keys(tab));
      return;
    }
    const fullTab = settings.fullTab.split(',');
    const ctrlTab = new Map(settings.ctrlTab.split(',').map(i => [i, true]));
    var minTab = fullTab.filter(x => ctrlTab.get(x) === undefined);
    // 根据用户类型来确定底Tab
    var order = minTab;
    if (await checkCanFullTabBar() || !order) {
      order = fullTab;
    }

    if (!order && isTabPath(currentPath)) {
      console.log("no order");
      wx.showModal({
        title: 'TabBar错误002',
        content: `请重进小程序。当前页面：${currentPath}`,
        showCancel: false
      });
      return;
    }

    // 存起来其他地方可以查看
    wx.setStorageSync('tabBarOrder', order)
    
    // 重新排序list
    var newList = [];
    for (const key of order) {
      const item = tab[key.trim()];
      if (!item) {
        continue;
      }
      newList.push(item);
    }
    this.setData({
      list: newList,
      showTabBar: true,
    });
  },
  attached() {
    var obj = this.createSelectorQuery();
    obj.select('.tab-bar-wrap').boundingClientRect(function (rect) {
      if (rect && rect.height) {
        wx.setStorageSync('tabBarHeight', Math.ceil(rect.height + 16));
      }
    }).exec();
  },
  methods: {
    async switchTab(e) {
      const { path, navigate } = e.currentTarget.dataset;
      if (path == this.data.activePath) {
        return;
      }

      // 分包功能入口（如拍照识猫）：直接跳转
      if (navigate) {
        wx.navigateTo({ url: `/${path}` });
        return;
      }

      // 喵地图权限检查
      if (path === 'pages/map/map') {
        const canUse = await checkCanUseMap();
        if (!canUse) {
          wx.showModal({
            title: '权限提示',
            content: '请向管理员申请喵地图权限',
            confirmText: '去申请',
            cancelText: '取消',
            success(res) {
              if (res.confirm) {
                wx.navigateTo({ url: '/pages/genealogy/applyMapAccess/applyMapAccess' });
              }
            }
          });
          return;
        }
      }

      const url = `/${path}`;
      wx.switchTab({url});
    },
    
    // 带有重试机制的读取设置
    async getSettings() {
      let maxTry = 3;
      let res = undefined;
      while (res === undefined && maxTry > 0) {
        res = await getGlobalSettings("tabBarCtrl");
        maxTry --;
        await sleep(300);
      }
      return res;
    },
  }
})