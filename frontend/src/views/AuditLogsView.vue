<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('安全审计') }}</p>
        <h1>{{ $t('操作审计日志') }}</h1>
        <p>{{ $t('由 Spring AOP 自动记录认证、权限变更与核心业务关键操作，仅具备审计权限的管理员可查看。') }}</p>
      </div>
    </section>

    <section class="card filter-card">
      <form class="filter-bar" @submit.prevent="search">
        <label class="field">
          <span>{{ $t('操作模块') }}</span>
          <select v-model="filters.module">
            <option value="">{{ $t('全部模块') }}</option>
            <option v-for="mod in modules" :key="mod" :value="mod">{{ message(mod) }}</option>
          </select>
        </label>
        <label class="field">
          <span>{{ $t('操作账号') }}</span>
          <input v-model.trim="filters.operatorUsername" :placeholder="$t('输入用户名关键字')" />
        </label>
        <label class="field">
          <span>{{ $t('执行结果') }}</span>
          <select v-model="filters.success">
            <option value="">{{ $t('全部') }}</option>
            <option value="true">{{ $t('成功') }}</option>
            <option value="false">{{ $t('失败') }}</option>
          </select>
        </label>
        <div class="filter-actions">
          <button class="button button-dark">{{ $t('查询') }}</button>
          <button class="button" type="button" @click="reset">{{ $t('重置') }}</button>
        </div>
      </form>
    </section>

    <section class="card table-card">
      <div class="table-meta">
        <strong>{{ $t('审计明细') }}</strong>
        <span>{{ $t('共') }} {{ page.total }} {{ $t('条记录 · 失败调用会记录异常摘要，不记录明文密码') }}</span>
      </div>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!page.records.length"
        :empty-text="$t('当前条件下没有审计日志。')"
        @retry="load"
      />
      <div v-if="!loading && !error && page.records.length" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>{{ $t('时间') }}</th>
              <th>{{ $t('操作人') }}</th>
              <th>{{ $t('模块 / 动作') }}</th>
              <th>{{ $t('请求接口') }}</th>
              <th>{{ $t('来源 IP') }}</th>
              <th>{{ $t('结果') }}</th>
              <th>{{ $t('耗时') }}</th>
              <th>{{ $t('说明') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in page.records" :key="item.id">
              <td class="nowrap">{{ dateTime(item.createdAt, true) }}</td>
              <td>
                <span class="cell-main">{{ item.operatorUsername || $t('匿名用户') }}</span>
                <span class="cell-sub">{{ item.operatorId ? `#${item.operatorId}` : $t('未登录') }}</span>
              </td>
              <td>
                <span class="cell-main">{{ message(item.action) }}</span>
                <span class="cell-sub">{{ message(item.module) }}</span>
              </td>
              <td>
                <span class="cell-main mono">{{ item.httpMethod }} {{ item.requestUri }}</span>
              </td>
              <td class="mono">{{ item.clientIp || '—' }}</td>
              <td>
                <span class="badge" :class="item.success ? 'badge-success' : 'badge-danger'">
                  {{ item.success ? $t('成功') : $t('失败') }}
                </span>
              </td>
              <td class="nowrap mono">{{ item.durationMs }} ms</td>
              <td class="description-cell">{{ message(item.errorMessage) || $t('正常执行') }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <AppPagination :page="page.page" :size="page.size" :total="page.total" :loading="loading" @change="changePage" />
    </section>
  </div>
</template>

<script setup>
import { message } from '../i18n.js'

import { onMounted, reactive, ref } from 'vue'
import { get } from '../api/client.js'
import { dateTime, emptyPage } from '../utils/format.js'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'

const modules = ['认证', '个人中心', '用户管理', '角色权限', '工单管理', '配件领料', '结算收款']
const page = ref({ ...emptyPage })
const filters = reactive({ module: '', operatorUsername: '', success: '' })
const loading = ref(false)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await get('/audit-logs', {
      page: page.value.page || 1,
      size: 10,
      module: filters.module,
      operatorUsername: filters.operatorUsername,
      success: filters.success,
    })
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}

function search() {
  page.value.page = 1
  load()
}

function reset() {
  filters.module = ''
  filters.operatorUsername = ''
  filters.success = ''
  search()
}

function changePage(value) {
  page.value.page = value
  load()
}

onMounted(load)
</script>
