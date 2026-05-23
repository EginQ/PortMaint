const users = {
  patrol: {
    id: 2,
    roleKey: 'patrol',
    username: 'patrol01',
    password: '123456',
    realName: 'Patrol User',
    roleName: 'Patrol',
    status: 'ENABLED',
    homePath: '/pages/patrol/home/index'
  },
  repair: {
    id: 3,
    roleKey: 'repair',
    username: 'repair01',
    password: '123456',
    realName: 'Repair User',
    roleName: 'Repair',
    status: 'ENABLED',
    homePath: '/pages/repair/home/index'
  }
}

const equipmentList = [
  {
    id: 1,
    code: 'EQ-CRANE-001',
    name: 'Quay Crane 1',
    typeName: 'Crane',
    model: 'QC-1200',
    location: 'Berth 1',
    status: 'NORMAL',
    nextMaintainDate: '2026-04-08'
  },
  {
    id: 2,
    code: 'EQ-BELT-006',
    name: 'Conveyor 6',
    typeName: 'Conveyor',
    model: 'CV-900',
    location: 'Bulk Yard',
    status: 'NEED_INSPECTION',
    nextMaintainDate: '2026-04-02'
  },
  {
    id: 3,
    code: 'EQ-POWER-003',
    name: 'Power Cabinet 3',
    typeName: 'Electrical',
    model: 'PD-3A',
    location: 'Power Room',
    status: 'FAULT',
    nextMaintainDate: '2026-04-01'
  }
]

const defects = [
  {
    id: 201,
    equipId: 3,
    equipmentName: 'Power Cabinet 3',
    inspectionId: 101,
    defectDesc: 'Cabinet temperature is high and breaker contact is burnt.',
    severity: 'HIGH',
    imageUrl: '',
    status: 'APPROVED',
    patrolUserId: 2,
    reviewUserId: 1,
    reviewResult: 'APPROVED',
    repairUserId: 3,
    reportTime: '2026-03-31 09:10',
    finishTime: ''
  },
  {
    id: 202,
    equipId: 2,
    equipmentName: 'Conveyor 6',
    inspectionId: 101,
    defectDesc: 'Roller is worn and belt offset is obvious.',
    severity: 'MEDIUM',
    imageUrl: '',
    status: 'PENDING_REPAIR',
    patrolUserId: 2,
    reviewUserId: 1,
    reviewResult: 'APPROVED',
    repairUserId: 3,
    reportTime: '2026-03-31 10:20',
    finishTime: ''
  }
]

const maintenancePlans = [
  {
    id: 301,
    planNo: 'MP-20260331-01',
    equipId: 1,
    equipmentName: 'Quay Crane 1',
    planType: 'ROUTINE',
    title: 'April routine maintenance for quay crane',
    content: 'Inspect wire rope, add grease, and test limit switch.',
    startTime: '2026-04-01',
    endTime: '2026-04-03',
    planStatus: 'APPROVED',
    creatorId: 1,
    reviewUserId: 1,
    reviewResult: 'APPROVED'
  }
]

const maintenanceRecords = [
  {
    id: 401,
    planId: 301,
    equipId: 1,
    equipmentName: 'Quay Crane 1',
    recordType: 'ROUTINE',
    maintenanceTime: '2026-03-30 15:20',
    maintenanceUser: 3,
    maintenanceDesc: 'Finished lubrication and brake inspection.',
    result: 'COMPLETED'
  }
]

module.exports = {
  users,
  equipmentList,
  defects,
  maintenancePlans,
  maintenanceRecords
}
