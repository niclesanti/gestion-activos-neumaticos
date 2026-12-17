import type { ParseKeys } from "i18next"
import {
  Circle,
  CircleArrowDown,
  CircleArrowUp,
  ShoppingCart,
  Warehouse,
  Wrench,
  type LucideIcon,
} from "lucide-react"

import type { TireEvent } from "@/features/tires/api/tires-api"

/** Clave de traducción válida del namespace `tires`. */
type TiresKey = ParseKeys<"tires">

/** Fila del detalle de un evento; sin valor se omite salvo que sea `required`. */
export type TireEventRow = {
  labelKey: TiresKey
  value: string | null
  /** Clave i18n del valor, para los que se traducen (tiene prioridad sobre `value`). */
  valueKey?: TiresKey
  required?: boolean
}

export type TireEventType = {
  icon: LucideIcon
  /** Clave i18n (namespace `tires`) de la etiqueta del tipo. */
  labelKey: TiresKey
  /** Resumen de una línea junto a la etiqueta; null si el tipo no lo tiene. */
  summary: (event: TireEvent) => string | null
  rows: (event: TireEvent) => TireEventRow[]
}

function unitAndPosition(event: TireEvent) {
  const parts = [event.unidad, event.posicion].filter(Boolean)
  return parts.length > 0 ? parts.join(" · ") : null
}

/**
 * Único lugar donde se define cómo se muestra cada tipo de evento. Un tipo
 * nuevo del backend se agrega acá (más su i18n `history.types.*`); uno que
 * todavía no figure usa `GENERIC_EVENT_TYPE`.
 */
const EVENT_TYPES: Record<string, TireEventType> = {
  COMPRA: {
    icon: ShoppingCart,
    labelKey: "history.types.COMPRA",
    summary: (event) => event.proveedor,
    rows: (event) => [
      {
        labelKey: "history.fields.supplier",
        value: event.proveedor,
        required: true,
      },
    ],
  },
  ASIGNACION: {
    icon: CircleArrowDown,
    labelKey: "history.types.ASIGNACION",
    summary: unitAndPosition,
    rows: (event) => [
      { labelKey: "history.fields.unit", value: event.unidad, required: true },
      {
        labelKey: "history.fields.position",
        value: event.posicion,
        required: true,
      },
      { labelKey: "history.fields.driver", value: event.conductor },
    ],
  },
  DESASIGNACION: {
    icon: CircleArrowUp,
    labelKey: "history.types.DESASIGNACION",
    summary: unitAndPosition,
    rows: (event) => [
      { labelKey: "history.fields.unit", value: event.unidad, required: true },
      {
        labelKey: "history.fields.position",
        value: event.posicion,
        required: true,
      },
      { labelKey: "history.fields.driver", value: event.conductor },
    ],
  },
  ENVIO_STOCK: {
    icon: Warehouse,
    labelKey: "history.types.ENVIO_STOCK",
    summary: (event) => event.centroAlmacenamiento,
    rows: (event) => [
      {
        labelKey: "history.fields.storageCenter",
        value: event.centroAlmacenamiento,
        required: true,
      },
    ],
  },
  ENVIO_REPARACION: {
    icon: Wrench,
    labelKey: "history.types.ENVIO_REPARACION",
    summary: (event) => event.servicioReparacion,
    rows: (event) => [
      {
        labelKey: "history.fields.repairService",
        value: event.servicioReparacion,
        required: true,
      },
      {
        labelKey: "history.fields.repairType",
        value: null,
        valueKey: event.tipoReparacion
          ? `repair.types.${event.tipoReparacion}`
          : undefined,
        required: true,
      },
    ],
  },
}

const GENERIC_EVENT_TYPE: TireEventType = {
  icon: Circle,
  labelKey: "history.types.generic",
  summary: () => null,
  rows: () => [],
}

export function getTireEventType(tipo: string): TireEventType {
  return EVENT_TYPES[tipo] ?? GENERIC_EVENT_TYPE
}
