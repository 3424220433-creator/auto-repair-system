<template>
  <aside v-if="note" :key="page" class="service-note" :class="{ 'art-first': note.artFirst }">
    <div class="note-copy">
      <h2>{{ $t(note.title) }}</h2>
      <p>{{ $t(note.text) }}</p>
    </div>
    <WorkshopDrawing :plate="note.plate" />
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import WorkshopDrawing from '../components/WorkshopDrawing.vue'

const props = defineProps({ page: String })
const notes = {
  vehicles: {
    plate: 'silhouette',
    title: '车辆履历',
    text: '打开一辆车的维保履历，查看历次工单、已交车次数和累计费用。',
  },
  appointments: {
    plate: 'cockpit',
    title: '到店之前',
    text: '仪表盘亮了哪盏灯？异响是在转弯时还是刹车时出现？预约时写下这些细节，方便技师判断。',
    artFirst: true,
  },
  'work-orders': {
    plate: 'engine',
    title: '跟踪维修进度',
    text: '打开工单，沿时间线查看从接车、报价到质检和交车的每一步。',
  },
  requisitions: {
    plate: 'brakes',
    title: '领料与退料',
    text: '发料时，系统会按申请数量扣减库存。退料时，先核对每种配件的已发数量和已退数量。',
  },
  quality: {
    plate: 'brakes',
    title: '交车之前',
    text: '按工单查看历次检查结果和质检说明。需要返修的项目会回到维修环节。',
    artFirst: true,
  },
  settlements: {
    plate: 'silhouette',
    title: '读懂结算单',
    text: '结算单分别列出维修项目和配件费用。打开关联工单，可以对照报价和实际用料。',
  },
  parts: {
    plate: 'engine',
    title: '库存不足时',
    text: '当库存降到预警值或更低时，配件会被标记。补货后可在库存流水中查看入库记录。',
    artFirst: true,
  },
  inventory: {
    plate: 'brakes',
    title: '追溯配件去向',
    text: '选中一种配件，对照每次变动前后的数量。入库和退料会增加库存，发料则会扣减库存。',
  },
}
const note = computed(() => notes[props.page])
</script>

<style>
.service-note {
  display: grid;
  grid-template-columns: minmax(0, 4fr) minmax(0, 6fr);
  align-items: center;
  gap: 6vw;
  padding-block: clamp(18px, 3vw, 52px) 0;
}
.note-copy {
  max-width: 32em;
}
.note-copy h2 {
  margin-bottom: .55em;
  font-size: clamp(24px, 2.15vw, 40px);
  letter-spacing: -.02em;
  font-weight: 530;
  line-height: 1.22;
}
.note-copy p {
  font-size: clamp(16px, 1.25vw, 22px);
  text-wrap: pretty;
  line-height: 1.7;
  color: #b9bbc2;
  margin: 0;
}
.note-copy:lang(zh-CN) p {
  font-size: clamp(15px, 1.14vw, 21px);
  line-height: 1.95;
}
@media (min-width: 701px) {
  .service-note.art-first {
    grid-template-columns: minmax(0, 6fr) minmax(0, 4fr);
  }
  .art-first .drawing {
    grid-area: 1 / 1;
  }
}
@media (max-width: 700px) {
  .service-note {
    grid-template-columns: 1fr;
    gap: 20px;
    padding-top: 44px;
  }
}
.page-content:has(> .service-note) .table-card > .state-empty {
  min-height: 0;
  padding: 20px 0;
  align-items: flex-start;
  text-align: left;
}
.page-content:has(.table-card > .state-error, .table-card > .state-panel .spinner) .service-note {
  display: none;
}
@supports (animation-timeline: view()) {
  @media (prefers-reduced-motion: no-preference) {
    .note-copy {
      animation: arrive ease-out both;
      animation-timeline: view();
      animation-range: entry 0% entry 76%;
    }
  }
}
</style>
