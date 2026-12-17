import type { InfiniteData } from "@tanstack/react-query"

import type { Address } from "@/lib/address"
import type { Page } from "@/lib/api/page"

/** Opción de un listado: se identifica por `publicId` (los nombres pueden repetirse). */
export type PagedOption = {
  publicId: string
  nombre: string
  domicilio: Address | null
}

/**
 * Las opciones de todas las páginas cargadas, sin repetidos: un alta entre dos
 * páginas puede correr un elemento y repetirlo.
 */
export function flattenPages<T extends PagedOption>(
  data: InfiniteData<Page<T>> | undefined
) {
  return [
    ...new Map(
      data?.pages
        .flatMap((page) => page.content)
        .map((option) => [option.publicId, option])
    ).values(),
  ]
}
