import type { Address } from "@/lib/address"
import { apiClient } from "@/lib/api/client"
import { DEFAULT_PAGE_SIZE, type Page } from "@/lib/api/page"

/**
 * Servicio activo del listado paginado (`ServicioReparacionOpcionDTO` del
 * backend): con su carga y su domicilio (opcional en un servicio), para
 * distinguirlo y no confundirlo por el nombre.
 */
export type RepairServiceChoice = {
  publicId: string
  nombre: string
  cantidadNeumaticosEnReparacion: number
  domicilio: Address | null
}

/** Una página de servicios activos (con `page` el backend pagina la respuesta). */
export async function getRepairServicesPage(page: number) {
  const { data } = await apiClient.get<Page<RepairServiceChoice>>(
    "/api/v1/servicios-reparacion",
    { params: { page, size: DEFAULT_PAGE_SIZE } }
  )
  return data
}
