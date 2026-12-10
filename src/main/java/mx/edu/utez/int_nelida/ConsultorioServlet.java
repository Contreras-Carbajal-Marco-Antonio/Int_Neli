package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.*; // Importa modelos y estructuras propias

import java.io.IOException; // Excepción de entrada/salida
import java.time.LocalDateTime; // Clase para manejar fecha y hora
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@WebServlet(name = "ConsultorioServlet", urlPatterns = "/consultorio") // Atiende las peticiones a /consultorio
public class ConsultorioServlet extends HttpServlet { // Servlet que maneja la consulta médica

    private static final Pattern PATRON_ENTERO_POSITIVO = Pattern.compile("^[1-9]\\d*$");
    private static final Pattern PATRON_CARACTERES_DOSIS = Pattern.compile("^[0-9a-zA-ZáéíóúÁÉÍÓÚüÜñÑ\\s.,/%°µ()-]+$");
    private static final Pattern PATRON_NUMERO = Pattern.compile("\\d+(?:[.,]\\d+)?");
    private static final Pattern PATRON_NEGATIVO = Pattern.compile("(^|\\s)-\\s*\\d");

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = trim(request.getParameter("accion")); // Lee la acción enviada por el formulario
        String error = null;
        String mensajeExito = "Operación realizada correctamente.";

        synchronized (SigouamStore.obtenerLock(getServletContext())) {
            switch (accion) { // Decide qué hacer según la acción
                case "agregar_accion": // Agregar diagnóstico/estudio/medicamento
                    error = agregarAccion(request);
                    mensajeExito = "Indicación añadida correctamente.";
                    break;
                case "deshacer": // Deshacer la última acción
                    deshacer(request);
                    mensajeExito = "Última indicación retirada.";
                    break;
                case "guardar_borrador": // Guardar sin finalizar
                    guardarBorrador(request);
                    mensajeExito = "Borrador guardado correctamente.";
                    break;
                case "finalizar": // Terminar la consulta
                    ResultadoFinalizacion res = finalizar(request);
                    error = res.error;
                    mensajeExito = res.mensajeExito;
                    break;
                default: // Acción desconocida
                    error = "La acción solicitada no es válida.";
                    break;
            }
        }

        if (SigouamStore.esAjax(request)) {
            if (error != null) {
                SigouamStore.responderJson(response, false, error);
            } else {
                SigouamStore.responderJson(response, true, mensajeExito);
            }
            return;
        }

        if (error != null) {
            request.getSession().setAttribute("errorConsultorio", error);
        }
        String vista = ("finalizar".equals(accion) && error == null) ? "historial" : "consultorio";
        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=" + vista);
    }

    private String agregarAccion(HttpServletRequest request) { // Registra una nueva acción clínica
        Paciente enAtencion = SigouamStore.pacienteEnAtencion(getServletContext());
        if (enAtencion == null) return "No hay un paciente en atención.";

        guardarCamposClinicos(request);

        ResultadoIndicacion validacion = validarYConstruirIndicacion(request, false);
        if (validacion.error != null) {
            return validacion.error;
        }

        int id = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_ACCION);
        validacion.accion.setId(id);
        SigouamStore.deshacer(getServletContext()).push(validacion.accion);
        return null;
    }

    private void deshacer(HttpServletRequest request) { // Quita la última acción registrada
        guardarCamposClinicos(request);
        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext());
        if (!pila.isEmpty()) {
            pila.pop();
        }
    }

    private void guardarBorrador(HttpServletRequest request) { // Guarda la consulta sin finalizarla
        guardarCamposClinicos(request);
    }

    private ResultadoFinalizacion finalizar(HttpServletRequest request) { // Cierra la consulta actual
        Paciente paciente = SigouamStore.pacienteEnAtencion(getServletContext());
        if (paciente == null) {
            return new ResultadoFinalizacion("No hay un paciente en atención para finalizar.", null);
        }

        guardarCamposClinicos(request);

        List<String> errores = new ArrayList<>();
        String sintomas = trim(request.getParameter("sintomas"));
        String signos = trim(request.getParameter("signos"));
        String antecedentes = trim(request.getParameter("antecedentes"));

        if (sintomas.isEmpty()) {
            errores.add("La sintomatología es obligatoria.");
        }
        if (signos.isEmpty()) {
            errores.add("Los signos vitales son obligatorios.");
        }
        if (antecedentes.isEmpty()) {
            errores.add("Los antecedentes son obligatorios.");
        }

        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext());
        boolean tieneAccionesPrevias = !pila.isEmpty();
        boolean tieneEntradaPendiente = hayEntradaPendienteIndicacion(request);

        AccionClinica accionPendiente = null;
        if (!tieneAccionesPrevias || tieneEntradaPendiente) {
            ResultadoIndicacion resInd = validarYConstruirIndicacion(request, true);
            if (resInd.error != null) {
                errores.add(resInd.error);
            } else {
                accionPendiente = resInd.accion;
            }
        }

        if (!errores.isEmpty()) {
            return new ResultadoFinalizacion(String.join(" ", errores), null);
        }

        // Reunir acciones en orden cronológico y verificar nuevamente existencias de todos los medicamentos
        Lista<AccionClinica> acciones = new Lista<>();
        AccionClinica[] ordenadas = pila.aArregloCronologico(new AccionClinica[0]);
        for (AccionClinica a : ordenadas) {
            acciones.agregar(a);
        }
        if (accionPendiente != null) {
            accionPendiente.setId(SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_ACCION));
            acciones.agregar(accionPendiente);
        }

        // Revalidación final de existencias en backend antes de emitir receta
        Map<String, Integer> totalesPorMedicamento = new LinkedHashMap<>();
        for (int i = 0; i < acciones.tamanio(); i++) {
            AccionClinica a = acciones.obtener(i);
            if (a.esMedicamento()) {
                String clave = a.getDescripcion();
                totalesPorMedicamento.put(clave,
                        totalesPorMedicamento.getOrDefault(clave, 0) + Math.max(1, a.getCantidad()));
            }
        }

        for (Map.Entry<String, Integer> entry : totalesPorMedicamento.entrySet()) {
            String nombreMed = entry.getKey();
            int solicitado = entry.getValue();
            Medicamento med = SigouamStore.buscarMedicamentoPorNombre(getServletContext(), nombreMed);
            int disponible = (med == null) ? 0 : Math.max(0, med.getCantidad());
            if (med == null || disponible <= 0 || solicitado > disponible) {
                return new ResultadoFinalizacion(
                        "No hay suficientes existencias de " + nombreMed + ". Disponibles: "
                                + disponible + (disponible == 1 ? " unidad." : " unidades."),
                        null
                );
            }
        }

        Consulta consulta = SigouamStore.consultaBorrador(getServletContext());
        if (consulta == null) {
            consulta = new Consulta(
                    SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA),
                    paciente);
        }

        consulta.setAcciones(acciones);
        consulta.setHoraFin(LocalDateTime.now());
        consulta.setPaciente(paciente);

        // Solo medicamentos van a farmacia
        Lista<AccionClinica> itemsReceta = new Lista<>();
        for (int i = 0; i < acciones.tamanio(); i++) {
            AccionClinica a = acciones.obtener(i);
            if (a.esMedicamento()) {
                itemsReceta.agregar(a);
            }
        }

        if (itemsReceta.tamanio() > 0) {
            int folioNum = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_RECETA);
            Receta receta = new Receta("RX-" + folioNum, paciente, itemsReceta);
            SigouamStore.colaFarmacia(getServletContext()).agregar(receta);
        }

        SigouamStore.historial(getServletContext()).push(consulta);
        SigouamStore.incrementarAtendidos(getServletContext());

        pila.vaciar();
        SigouamStore.setPacienteEnAtencion(getServletContext(), null);
        SigouamStore.setConsultaBorrador(getServletContext(), null);

        String msg = itemsReceta.tamanio() > 0
                ? "Consulta finalizada y enviada a farmacia correctamente."
                : "Consulta finalizada correctamente.";
        return new ResultadoFinalizacion(null, msg);
    }

    private boolean hayEntradaPendienteIndicacion(HttpServletRequest request) {
        String tipo = trim(request.getParameter("tipo"));
        if ("diagnostico".equals(tipo)) {
            return !trim(request.getParameter("diagnosticoTexto")).isEmpty()
                    || !trim(request.getParameter("descripcion")).isEmpty();
        }
        if ("estudio".equals(tipo)) {
            return !trim(request.getParameter("estudioTexto")).isEmpty()
                    || !trim(request.getParameter("descripcion")).isEmpty();
        }
        String medId = trim(request.getParameter("medicamentoId"));
        String desc = trim(request.getParameter("descripcion"));
        String dosis = trim(request.getParameter("dosis"));
        String frecuencia = trim(request.getParameter("frecuencia"));
        String cantidad = trim(request.getParameter("cantidad"));
        return !medId.isEmpty() || !desc.isEmpty() || !dosis.isEmpty()
                || !frecuencia.isEmpty() || (!cantidad.isEmpty() && !"1".equals(cantidad));
    }

    private ResultadoIndicacion validarYConstruirIndicacion(HttpServletRequest request, boolean soloMostrarPrimerError) {
        String tipo = trim(request.getParameter("tipo"));
        if (tipo.isEmpty()) tipo = "medicamento";

        if ("medicamento".equals(tipo)) {
            String medIdStr = trim(request.getParameter("medicamentoId"));
            String descFallback = trim(request.getParameter("descripcion"));
            String dosis = trim(request.getParameter("dosis"));
            String frecuencia = trim(request.getParameter("frecuencia"));
            String cantidadTexto = trim(request.getParameter("cantidad"));

            Medicamento med = null;
            if (!medIdStr.isEmpty()) {
                int medId = parseInt(medIdStr, -1);
                if (medId >= 0) {
                    med = SigouamStore.buscarMedicamentoPorId(getServletContext(), medId);
                }
            } else if (!descFallback.isEmpty()) {
                med = SigouamStore.buscarMedicamentoPorNombre(getServletContext(), descFallback);
            }

            if (medIdStr.isEmpty() && descFallback.isEmpty()) {
                return ResultadoIndicacion.error("Debes seleccionar un medicamento.");
            }
            if (med == null) {
                return ResultadoIndicacion.error("El medicamento seleccionado no existe en el catálogo.");
            }
            if (med.getCantidad() <= 0) {
                return ResultadoIndicacion.error("El medicamento seleccionado está agotado (0 existencias).");
            }

            String errDosis = validarDosis(dosis);
            if (errDosis != null) {
                return ResultadoIndicacion.error(errDosis);
            }

            if (frecuencia.isEmpty()) {
                return ResultadoIndicacion.error("La frecuencia es obligatoria.");
            }

            if (cantidadTexto.isEmpty() || !PATRON_ENTERO_POSITIVO.matcher(cantidadTexto).matches()) {
                return ResultadoIndicacion.error("La cantidad debe ser un número entero positivo mayor a cero.");
            }
            int cantidad = Integer.parseInt(cantidadTexto);

            int yaEnReceta = calcularCantidadEnPila(med.getNombre());
            int disponiblesRestantes = Math.max(0, med.getCantidad() - yaEnReceta);
            if (cantidad + yaEnReceta > med.getCantidad()) {
                String unidad = (disponiblesRestantes == 1) ? " unidad." : " unidades.";
                String extra = yaEnReceta > 0 ? " (Ya en receta: " + yaEnReceta + ")" : "";
                return ResultadoIndicacion.error(
                        "No hay suficientes existencias de este medicamento. Disponibles: "
                                + disponiblesRestantes + unidad + extra
                );
            }

            return ResultadoIndicacion.ok(new AccionClinica(0, "medicamento", med.getNombre(), dosis, frecuencia, cantidad));
        }

        if ("diagnostico".equals(tipo)) {
            String diagnostico = trim(request.getParameter("diagnosticoTexto"));
            if (diagnostico.isEmpty()) {
                diagnostico = trim(request.getParameter("descripcion"));
            }
            if (diagnostico.isEmpty()) {
                return ResultadoIndicacion.error("El campo de diagnóstico no debe estar vacío.");
            }
            return ResultadoIndicacion.ok(new AccionClinica(0, "diagnostico", diagnostico, "", "", 0));
        }

        if ("estudio".equals(tipo)) {
            String estudio = trim(request.getParameter("estudioTexto"));
            if (estudio.isEmpty()) {
                estudio = trim(request.getParameter("descripcion"));
            }
            if (estudio.isEmpty()) {
                return ResultadoIndicacion.error("El campo de estudio no debe estar vacío.");
            }
            return ResultadoIndicacion.ok(new AccionClinica(0, "estudio", estudio, "", "", 0));
        }

        return ResultadoIndicacion.error("Tipo de indicación no válido.");
    }

    private int calcularCantidadEnPila(String nombreMedicamento) {
        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext());
        AccionClinica[] actuales = pila.aArregloCronologico(new AccionClinica[0]);
        int suma = 0;
        for (AccionClinica a : actuales) {
            if (a.esMedicamento() && a.getDescripcion() != null
                    && a.getDescripcion().equalsIgnoreCase(nombreMedicamento)) {
                suma += Math.max(0, a.getCantidad());
            }
        }
        return suma;
    }

    public static String validarDosis(String dosis) {
        String valor = trim(dosis);
        if (valor.isEmpty()) {
            return "La dosis es obligatoria.";
        }
        if (PATRON_NEGATIVO.matcher(valor).find()) {
            return "La dosis debe tener una cantidad válida mayor que cero.";
        }
        if (!PATRON_CARACTERES_DOSIS.matcher(valor).matches()) {
            return "La dosis contiene caracteres no válidos. Usa números y unidades de medición (ej. 500 mg).";
        }
        Matcher m = PATRON_NUMERO.matcher(valor);
        if (!m.find()) {
            return "La dosis debe incluir una cantidad numérica mayor que cero (ej. 500 mg).";
        }
        try {
            double numero = Double.parseDouble(m.group().replace(',', '.'));
            if (numero <= 0) {
                return "La dosis debe ser mayor que cero.";
            }
        } catch (NumberFormatException e) {
            return "La dosis no tiene una cantidad numérica válida.";
        }
        return null;
    }

    private void guardarCamposClinicos(HttpServletRequest request) { // Copia los campos del formulario al borrador
        Consulta consulta = SigouamStore.consultaBorrador(getServletContext());
        if (consulta == null) {
            Paciente p = SigouamStore.pacienteEnAtencion(getServletContext());
            if (p == null) return;
            consulta = new Consulta(
                    SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA), p);
            SigouamStore.setConsultaBorrador(getServletContext(), consulta);
        }
        String sintomas = request.getParameter("sintomas");
        String antecedentes = request.getParameter("antecedentes");
        String observaciones = request.getParameter("observaciones");
        String signos = request.getParameter("signos");
        if (sintomas != null) consulta.setSintomas(sintomas.trim());
        if (antecedentes != null) consulta.setAntecedentes(antecedentes.trim());
        if (observaciones != null) consulta.setObservaciones(observaciones.trim());
        if (signos != null) consulta.setSignosVitales(signos.trim());
    }

    private static String trim(String v) {
        return v == null ? "" : v.trim();
    }

    private static int parseInt(String v, int def) {
        try {
            return Integer.parseInt(v);
        } catch (Exception e) {
            return def;
        }
    }

    private static final class ResultadoIndicacion {
        final AccionClinica accion;
        final String error;

        private ResultadoIndicacion(AccionClinica accion, String error) {
            this.accion = accion;
            this.error = error;
        }

        static ResultadoIndicacion ok(AccionClinica accion) {
            return new ResultadoIndicacion(accion, null);
        }

        static ResultadoIndicacion error(String error) {
            return new ResultadoIndicacion(null, error);
        }
    }

    private static final class ResultadoFinalizacion {
        final String error;
        final String mensajeExito;

        ResultadoFinalizacion(String error, String mensajeExito) {
            this.error = error;
            this.mensajeExito = mensajeExito;
        }
    }
}
