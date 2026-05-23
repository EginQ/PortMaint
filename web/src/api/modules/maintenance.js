import { http } from '../http'

export const maintenanceApi = {
  listPlans(query = '') {
    return http.get(`/maintenance-plans${query}`)
  },
  listRecords(query = '') {
    return http.get(`/maintenance-records${query}`)
  },
  listInspections(query = '') {
    return http.get(`/inspections${query}`)
  },
  listDefects(query = '') {
    return http.get(`/defects${query}`)
  }
}
