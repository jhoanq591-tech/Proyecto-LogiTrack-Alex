package com.logitrack.service;

import java.time.LocalDate;
import java.util.List;

import com.logitrack.dto.response.DashboardResponseDto;
import com.logitrack.dto.response.MovimientoResponseDto;
import com.logitrack.dto.response.ProductoResponseDto;
import com.logitrack.dto.response.ResumenResponseDto;

public interface ReporteService {

    /** Productos con stock total menor a 10, del que menos tiene al que más. */
    List<ProductoResponseDto> productosStockBajo();

    /** Movimientos entre dos fechas, ambas inclusive (BETWEEN), del más reciente al más antiguo. */
    List<MovimientoResponseDto> movimientosPorFechas(LocalDate desde, LocalDate hasta);

    /** Stock total por bodega y los productos más movidos. */
    ResumenResponseDto resumen();

    /**
     * Todo lo del resumen más totales, productos con stock bajo y los últimos movimientos, calculado en el
     * momento de la consulta: el cliente "actualiza" volviendo a llamarlo.
     */
    DashboardResponseDto dashboard();
}
