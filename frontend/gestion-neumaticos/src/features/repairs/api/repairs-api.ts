import type { Address } from "@/lib/address"
import { apiClient } from "@/lib/api/client"
import { DEFAULT_PAGE_SIZE, type Page } from "@/lib/api/page"

/** Servicio activo con su carga y domicilio (`ServicioReparacionOpcionDTO`). */
export type RepairService = {
  publicId: string
  nombre: string
  cantidadNeumaticosEnReparacion: number
  domicilio: Address | null
}

/** Una página de servicios activos, ordenados por nombre. */
export async function getRepairServices(page: number) {
  const { data } = await apiClient.get<Page<RepairService>>(
    "/api/v1/servicios-reparacion",
    { params: { page, size: DEFAULT_PAGE_SIZE } }
  )
  return data
}

/** Estado técnico (`EstadoNeumatico` del backend). */
export type RepairTireStatus =
  | "NUEVO"
  | "NUEVO_USADO"
  | "HOMBROS"
  | "RECAPADO"
  | "RECAPADO_USADO"
  | "RECAPADO_SIN_GARANTIA"
  | "DE_BAJA"

/** Tipo de reparación pedido en el envío (`TipoReparacion` del backend). */
export type RepairType = "HOMBROS" | "RECAPADO" | "VULCANIZADO" | "OTROS"

/**
 * Neumático que está en reparación en un servicio
 * (`NeumaticoEnReparacionDTO`). Tipo y fecha son null mientras el evento de
 * envío del historial (asíncrono) no se registró.
 */
export type RepairTire = {
  publicId: string
  numeroSerie: string | null
  marca: string
  estadoActual: RepairTireStatus
  tipoReparacion: RepairType | null
  fechaEnvio: string | null
}

/** Campos por los que el backend ordena el detalle (lista blanca). */
export type RepairTireSortField = "numeroSerie" | "fechaEnvio"

export type RepairTireSort = {
  field: RepairTireSortField
  direction: "asc" | "desc"
}

/** Una página de los neumáticos en reparación de un servicio. */
export async function getServiceTires(
  servicePublicId: string,
  page: number,
  sort: RepairTireSort
) {
  const { data } = await apiClient.get<Page<RepairTire>>(
    `/api/v1/servicios-reparacion/${servicePublicId}/neumaticos`,
    {
      params: {
        page,
        size: DEFAULT_PAGE_SIZE,
        sort: `${sort.field},${sort.direction}`,
      },
    }
  )
  return data
}
