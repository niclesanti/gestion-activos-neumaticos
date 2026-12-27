import type * as React from "react"

/**
 * Contrato entre la ficha del neumático (feature `tires`, HU-14) y las
 * páginas de otros features que la abren (stock de un centro, HU-40). Un
 * feature no puede importar otro: `router.tsx` compone la ficha y la pasa.
 */
export type TireDetailProps = {
  /** Neumático elegido; null = ficha cerrada (no consulta). */
  publicId: string | null
  /** Número de serie de la fila elegida: título mientras llega la ficha. */
  serialNumber: string | null
  onClose: () => void
}

export type RenderTireDetail = (props: TireDetailProps) => React.ReactNode
