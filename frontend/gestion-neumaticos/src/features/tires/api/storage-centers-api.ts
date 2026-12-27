import type { Address } from "@/lib/address"
import { apiClient } from "@/lib/api/client"
import { DEFAULT_PAGE_SIZE, type Page } from "@/lib/api/page"

/** Centro activo con su stock (`CentroAlmacenamientoListadoDTO` del backend). */
export type StorageCenterOption = {
  publicId: string
  nombre: string
  cantidadNeumaticosEnStock: number
}

/** Centros activos ordenados por nombre (sin paginar: son pocos). */
export async function getStorageCenters() {
  const { data } = await apiClient.get<StorageCenterOption[]>(
    "/api/v1/centros-almacenamiento"
  )
  return data
}

/**
 * Centro del listado paginado (`CentroAlmacenamientoOpcionDTO`): suma el
 * domicilio para distinguir centros con el mismo nombre.
 */
export type StorageCenterChoice = StorageCenterOption & {
  domicilio: Address | null
}

/** Una página de centros activos (con `page` el backend pagina la respuesta). */
export async function getStorageCentersPage(page: number) {
  const { data } = await apiClient.get<Page<StorageCenterChoice>>(
    "/api/v1/centros-almacenamiento",
    { params: { page, size: DEFAULT_PAGE_SIZE } }
  )
  return data
}
