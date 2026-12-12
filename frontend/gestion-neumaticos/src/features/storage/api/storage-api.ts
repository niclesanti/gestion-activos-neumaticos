import type { Address } from "@/lib/address"
import { apiClient } from "@/lib/api/client"
import { DEFAULT_PAGE_SIZE, type Page } from "@/lib/api/page"

/** Centro activo con su stock y domicilio (`CentroAlmacenamientoOpcionDTO`). */
export type StorageCenter = {
  publicId: string
  nombre: string
  cantidadNeumaticosEnStock: number
  domicilio: Address | null
}

/** Una página de centros activos, ordenados por nombre. */
export async function getStorageCenters(page: number) {
  const { data } = await apiClient.get<Page<StorageCenter>>(
    "/api/v1/centros-almacenamiento",
    { params: { page, size: DEFAULT_PAGE_SIZE } }
  )
  return data
}

/** Estado técnico (`EstadoNeumatico` del backend). */
export type StockTireStatus =
  | "NUEVO"
  | "NUEVO_USADO"
  | "HOMBROS"
  | "RECAPADO"
  | "RECAPADO_USADO"
  | "RECAPADO_SIN_GARANTIA"
  | "DE_BAJA"

/** Neumático en stock (subconjunto de `NeumaticoListadoDTO`). */
export type StockTire = {
  publicId: string
  numeroSerie: string | null
  marca: string
  estadoActual: StockTireStatus
}

/**
 * Una página del stock de un centro: sus neumáticos activos en stock. La
 * situación se filtra además del centro porque un neumático que sale del
 * centro (p. ej. a reparación) puede conservar la referencia.
 */
export async function getCenterStock(centerPublicId: string, page: number) {
  const { data } = await apiClient.get<Page<StockTire>>("/api/v1/neumaticos", {
    params: {
      centro: centerPublicId,
      situacion: "EN_STOCK",
      page,
      size: DEFAULT_PAGE_SIZE,
      sort: "numeroSerie,asc",
    },
  })
  return data
}
