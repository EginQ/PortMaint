export const menuGroups = [
  {
    title: '工作台',
    items: [{ label: '审核首页', to: '/' }]
  },
  {
    title: '审核中心',
    items: [
      { label: '维保计划审核', to: '/audit/plan' },
      { label: '缺陷复核审核', to: '/audit/defect' },
      { label: '采购材料提交', to: '/audit/purchase' },
      { label: '采购材料审批', to: '/audit/purchase-approve' }
    ]
  },
  {
    title: '设备维保档案',
    items: [
      { label: '设备台账', to: '/equipment/ledger' },
      { label: '设备详情', to: '/equipment/detail' }
    ]
  },
  {
    title: '维保执行管理',
    items: [
      { label: '维保计划管理', to: '/maintenance/plan' },
      { label: '维保记录管理', to: '/maintenance/record' },
      { label: '巡检记录管理', to: '/maintenance/inspection' },
      { label: '缺陷工单管理', to: '/maintenance/defect' }
    ]
  },
  {
    title: '物资与消耗',
    items: [
      { label: '物资主数据', to: '/material/master' },
      { label: '采购材料管理', to: '/material/purchase' },
      { label: '物资消耗流水', to: '/material/usage' }
    ]
  },
  {
    title: '统计分析',
    items: [
      { label: '维保统计', to: '/stats/maintenance' },
      { label: '故障统计', to: '/stats/defect' },
      { label: '物资统计', to: '/stats/material' }
    ]
  },
  {
    title: '系统管理',
    items: [{ label: '用户与角色', to: '/system/users' }]
  }
]
