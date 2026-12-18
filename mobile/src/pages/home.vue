<script setup>
import {computed, ref} from 'vue'
import {onBackPress} from '@dcloudio/uni-app'

const cats = [
 [9,'橘子','公','橘猫','图书馆','喜欢在窗边晒太阳，听到脚步声就会抬头。'],
 [5,'奶盖','母','奶牛猫','一食堂','总爱端坐在台阶上，等过路同学打招呼。'],
 [8,'元宝','公','狸花猫','教学楼','嗓门很大，远远就能听到它的招呼声。'],
 [6,'豆沙','母','狸花猫','图书馆','慢热又安静，喜欢躲在长椅下打盹。'],
 [11,'糯米','母','其他','一食堂','活泼好动，最爱追随风飘落的树叶。'],
 [3,'年糕','公','其他','教学楼','喜欢观察小鸟，偶尔会对着树梢碎碎念。'],
 [1,'十一','母','狸花猫','运动场','常在傍晚的台阶上休息，胆子很小。'],
 [0,'胡椒','公','狸花猫','运动场','日落后才出来散步，喜欢在草丛边探头。']
].map(([id,name,sex,coat,area,bio])=>({id,name,sex,coat,area,bio,photo:'/static/'+id+'.jpg'}))
const tabs=['猫谱','发现','收藏','我的']
const icons=['paw-print','compass','heart','user-round']
const coats=['全部', ...new Set(cats.map(c=>c.coat))]
const areas=['不限', ...new Set(cats.map(c=>c.area))]
const tab=ref(0), query=ref(''), coat=ref('全部'), area=ref('不限'), sex=ref('不限')
const detail=ref(null), panel=ref(false)
const likes=ref(uni.getStorageSync('furry-likes')||[])
const favorites=computed(()=>cats.filter(c=>likes.value.includes(c.id)))
const filtered=computed(()=>cats.filter(c=>
 (coat.value==='全部'||coat.value===c.coat) &&
 (area.value==='不限'||area.value===c.area) &&
 (sex.value==='不限'||sex.value===c.sex) &&
 (c.name+c.coat+c.area).includes(query.value.trim())))
function toggle(id){
 const next=likes.value.includes(id)?likes.value.filter(i=>i!==id):[...likes.value,id]
 uni.setStorageSync('furry-likes',next)
 likes.value=next
}
function reset(){
 coat.value='全部'; query.value=''; area.value=sex.value='不限'
}
function switchTab(i){
 tab.value=i
 uni.pageScrollTo({scrollTop:0,duration:0})
}
function randomCat(){
 const pool=cats.filter(c=>c.id!==detail.value?.id)
 detail.value=pool[Math.floor(Math.random()*pool.length)]
}
onBackPress(()=>{
 if(detail.value||panel.value){detail.value=null;panel.value=false;return true}
})
function noop(){}
let top=12
// #ifdef MP-WEIXIN
top=uni.getMenuButtonBoundingClientRect().top
// #endif
</script>

<template>
<view class="shell" :style="{paddingTop:top+'px'}">
 <view class="row head">
  <image class="logo" src="/static/logo.svg"/>成大 Furry
  <!-- #ifdef H5 -->
  <view class="row campus"><image class="ico" src="/static/map-pin.svg"/>成都大学</view>
  <!-- #endif -->
 </view>
 <template v-if="tab===0">
  <view class="row search">
   <image class="ico" src="/static/search.svg"/>
   <input v-model="query" placeholder="搜索猫咪名字、毛色或地点" placeholder-style="color:#93968d" confirm-type="search"/>
   <image v-if="query" class="ico" src="/static/x.svg" @tap="query=''"/>
  </view>
  <view v-if="!query" class="hero">
   <image class="banner" src="/static/banner.svg" mode="scaleToFill"/>
   <view class="copy">
    <view class="headline">今天遇见谁？</view>
    <view class="sub">认识一位成大毛孩子</view>
    <view class="row action" @tap="randomCat"><image class="ico" src="/static/dices.svg"/>随机遇见</view>
   </view>
  </view>
  <view class="row section">猫咪图鉴<text class="count">{{filtered.length}} 只</text>
   <view class="row filter" :class="{active:area!=='不限'||sex!=='不限'}" @tap="panel=true">
    <image class="ico" src="/static/sliders-horizontal.svg"/>筛选{{area!=='不限'||sex!=='不限'?' •':''}}
   </view>
  </view>
  <view class="row chips"><view v-for="item in coats" :key="item" :class="{chosen:coat===item}" @tap="coat=item">{{item}}</view></view>
 </template>
 <view v-else class="section">{{['','校园发现','我的收藏','我的'][tab]}}</view>
 <template v-if="tab===0||tab===2">
  <view class="grid">
   <view class="card" v-for="c in (tab===0?filtered:favorites)" :key="c.id" @tap="detail=c">
    <image class="portrait" mode="aspectFill" :src="c.photo" lazy-load/>
    <view class="heart" @tap.stop="toggle(c.id)"><image class="ico" :src="likes.includes(c.id)?'/static/liked.svg':'/static/heart.svg'"/></view>
    <view class="info">
     <view class="row name">{{c.name}}<text class="sex" :class="{girl:c.sex==='母'}">{{c.sex==='母'?'♀':'♂'}}</text></view>
     <view class="row place"><image class="ico" src="/static/map-pin.svg"/>{{c.area}}<text class="dot">·</text>{{c.coat}}</view>
    </view>
   </view>
  </view>
  <view v-if="!(tab===0?filtered:favorites).length" class="empty">
   {{tab===0?'没有找到符合条件的猫咪':'点一下照片上的爱心，就能收藏猫咪'}}
   <view class="action" @tap="reset();switchTab(0)">{{tab===0?'清除筛选':'去看猫谱'}}</view>
  </view>
 </template>
 <template v-if="tab===1">
  <view class="article" v-for="c in cats" :key="c.id" @tap="detail=c">
   <image mode="aspectFill" :src="c.photo" lazy-load/>
   <view class="info"><view class="name">{{c.name}} · {{c.area}}</view>{{c.bio}}</view>
  </view>
 </template>
 <template v-if="tab===3">
  <view class="article info">
   <view class="row name" @tap="switchTab(2)">我的收藏 · {{favorites.length}} 只<image class="ico end" src="/static/chevron-right.svg"/></view>
   收藏仅保存在当前设备上。
  </view>
  <view class="article info"><view class="name">校园观猫公约</view>保持距离，不追赶、不围堵。拍照时关闭闪光灯，别打扰正在休息的猫咪。</view>
 </template>
 <view class="note">界面预览 · 猫咪资料及地点均为示例</view>
 <view class="nav row">
  <view v-for="(label,i) in tabs" :key="label" :class="{active:tab===i}" @tap="switchTab(i)">
   <image :src="'/static/'+icons[i]+(tab===i?'-on':'')+'.svg'"/>{{label}}
  </view>
 </view>
 <view v-if="detail||panel" class="overlay" @tap="detail=null;panel=false" @touchmove.stop.prevent="noop">
  <view class="sheet" @tap.stop>
   <view class="heart" @tap="detail=null;panel=false"><image class="ico" src="/static/x.svg"/></view>
   <template v-if="detail">
    <image class="full" :src="detail.photo" mode="aspectFill"/>
    <view class="body">
     <view class="name">{{detail.name}} · {{detail.sex}}</view>
     <view class="place">{{detail.area}} · {{detail.coat}} · 示例档案</view>
     <view class="bio">{{detail.bio}}</view>
     <view class="row buttons"><view class="action" @tap="randomCat">再遇见一只</view><view class="action" @tap="toggle(detail.id)">{{likes.includes(detail.id)?'取消收藏':'收藏猫咪'}}</view></view>
    </view>
   </template>
   <view v-else class="body">
    <view class="name">筛选猫咪</view>
    <view class="bio">活动区域</view>
    <view class="row chips"><view v-for="a in areas" :key="a" :class="{chosen:a===area}" @tap="area=a">{{a}}</view></view>
    <view class="bio">性别</view>
    <view class="row chips"><view v-for="s in ['不限','公','母']" :key="s" :class="{chosen:s===sex}" @tap="sex=s">{{s}}</view></view>
    <view class="row buttons"><view class="action" @tap="reset">重置全部</view><view class="action" @tap="panel=false">查看 {{filtered.length}} 只猫咪</view></view>
   </view>
  </view>
 </view>
</view>
</template>
<style>
@import './home.css';
</style>
