package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.*; // Importa modelos y estructuras propias

import java.io.IOException; // Excepción de entrada/salida
import java.time.LocalDateTime; // Clase para manejar fecha y hora

@WebServlet(name = "ConsultorioServlet", urlPatterns = "/consultorio") // Atiende las peticiones a /consultorio
public class ConsultorioServlet extends HttpServlet { // Servlet que maneja la consulta médica

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        if (accion == null) accion = ""; // Evita null para el switch

        switch (accion) { // Decide qué hacer según la acción
            case "agregar_accion": // Agregar diagnóstico/estudio/medicamento
                agregarAccion(request); // Registra la acción clínica
                break; // Sale del switch
            case "deshacer": // Deshacer la última acción
                deshacer(); // Quita la última acción de la pila
                break; // Sale del switch
            case "guardar_borrador": // Guardar sin finalizar
                guardarBorrador(request); // Guarda los campos clínicos
                break; // Sale del switch
            case "finalizar": // Terminar la consulta
                finalizar(request); // Cierra la consulta y genera receta
                break; // Sale del switch
            default: // Acción desconocida
                break; // No hace nada
        }

        String vista = "finalizar".equals(accion) ? "historial" : "consultorio"; // Al finalizar va a historial, si no se queda en consultorio
        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=" + vista); // Redirige a la vista correspondiente
    }

    private void agregarAccion(HttpServletRequest request) { // Registra una nueva acción clínica
        Paciente enAtencion = SigouamStore.pacienteEnAtencion(getServletContext()); // Paciente en consulta
        if (enAtencion == null) return; // Sin paciente no se registra nada

        String tipo = trim(request.getParameter("tipo")); // Tipo de acción
        String descripcion = trim(request.getParameter("descripcion")); // Descripción de la acción
        String dosis = trim(request.getParameter("dosis")); // Dosis (si es medicamento)
        String frecuencia = trim(request.getParameter("frecuencia")); // Frecuencia (si es medicamento)
        int cantidad = parseInt(request.getParameter("cantidad"), 1); // Cantidad (por defecto 1)

        if (descripcion.isEmpty()) return; // Sin descripción no se registra
        if (tipo.isEmpty()) tipo = "medicamento"; // Tipo por defecto: medicamento

        int id = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_ACCION); // Genera id para la acción
        AccionClinica accion = new AccionClinica(id, tipo, descripcion, dosis, frecuencia, cantidad); // Crea la acción
        SigouamStore.deshacer(getServletContext()).push(accion); // La apila (permite deshacer)
        guardarCamposClinicos(request); // Guarda también los campos del formulario
    }

    private void deshacer() { // Quita la última acción registrada
        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext()); // Obtiene la pila de acciones
        if (!pila.isEmpty()) { // Si hay acciones
            pila.pop(); // Elimina la más reciente
        }
    }

    private void guardarBorrador(HttpServletRequest request) { // Guarda la consulta sin finalizarla
        guardarCamposClinicos(request); // Guarda los campos del formulario
    }

    private void finalizar(HttpServletRequest request) { // Cierra la consulta actual
        Paciente paciente = SigouamStore.pacienteEnAtencion(getServletContext()); // Paciente en consulta
        if (paciente == null) return; // Sin paciente no hay nada que finalizar

        guardarCamposClinicos(request); // Guarda los últimos datos del formulario
        Consulta consulta = SigouamStore.consultaBorrador(getServletContext()); // Obtiene la consulta en curso
        if (consulta == null) { // Si no existe borrador
            consulta = new Consulta( // Crea una consulta nueva
                    SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA), // con un id nuevo
                    paciente); // para el paciente actual
        }

        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext()); // Pila con las acciones registradas
        Lista<AccionClinica> acciones = new Lista<>(); // Lista donde se copiarán las acciones
        AccionClinica[] ordenadas = pila.aArregloCronologico(new AccionClinica[0]); // Acciones en orden de registro
        for (AccionClinica a : ordenadas) { // Recorre cada acción
            acciones.agregar(a); // La agrega a la lista
        }
        consulta.setAcciones(acciones); // Asigna las acciones a la consulta
        consulta.setHoraFin(LocalDateTime.now()); // Registra la hora de fin
        consulta.setPaciente(paciente); // Asegura el paciente de la consulta

        // Solo medicamentos van a farmacia
        Lista<AccionClinica> itemsReceta = new Lista<>(); // Lista de medicamentos para la receta
        for (int i = 0; i < acciones.tamanio(); i++) { // Recorre todas las acciones
            AccionClinica a = acciones.obtener(i); // Acción actual
            if (a.esMedicamento()) { // Si es un medicamento
                itemsReceta.agregar(a); // Se agrega a la receta
            }
        }

        if (itemsReceta.tamanio() > 0) { // Si hay medicamentos recetados
            int folioNum = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_RECETA); // Genera número de folio
            Receta receta = new Receta("RX-" + folioNum, paciente, itemsReceta); // Crea la receta
            SigouamStore.colaFarmacia(getServletContext()).agregar(receta); // La envía a la cola de farmacia
        }

        SigouamStore.historial(getServletContext()).push(consulta); // Guarda la consulta en el historial
        SigouamStore.incrementarAtendidos(getServletContext()); // Suma un atendido del día

        pila.vaciar(); // Limpia la pila de acciones
        SigouamStore.setPacienteEnAtencion(getServletContext(), null); // Libera el consultorio
        SigouamStore.setConsultaBorrador(getServletContext(), null); // Borra el borrador
    }

    private void guardarCamposClinicos(HttpServletRequest request) { // Copia los campos del formulario al borrador
        Consulta consulta = SigouamStore.consultaBorrador(getServletContext()); // Obtiene el borrador
        if (consulta == null) { // Si no existe borrador
            Paciente p = SigouamStore.pacienteEnAtencion(getServletContext()); // Obtiene el paciente en consulta
            if (p == null) return; // Sin paciente no se guarda nada
            consulta = new Consulta( // Crea un borrador nuevo
                    SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA), p); // con id nuevo y el paciente
            SigouamStore.setConsultaBorrador(getServletContext(), consulta); // Lo guarda en el contexto
        }
        String sintomas = request.getParameter("sintomas"); // Lee síntomas
        String impresion = request.getParameter("impresion"); // Lee impresión diagnóstica
        String antecedentes = request.getParameter("antecedentes"); // Lee antecedentes
        String observaciones = request.getParameter("observaciones"); // Lee observaciones
        String signos = request.getParameter("signos"); // Lee signos vitales
        if (sintomas != null) consulta.setSintomas(sintomas.trim()); // Guarda síntomas si llegaron
        if (impresion != null) consulta.setImpresionDiagnostica(impresion.trim()); // Guarda impresión si llegó
        if (antecedentes != null) consulta.setAntecedentes(antecedentes.trim()); // Guarda antecedentes si llegaron
        if (observaciones != null) consulta.setObservaciones(observaciones.trim()); // Guarda observaciones si llegaron
        if (signos != null) consulta.setSignosVitales(signos.trim()); // Guarda signos vitales si llegaron
    }

    private static String trim(String v) { // Limpia un texto evitando null
        return v == null ? "" : v.trim(); // Null se vuelve "", si no se recortan espacios
    }

    private static int parseInt(String v, int def) { // Convierte texto a entero con valor por defecto
        try { // Intenta convertir
            return Integer.parseInt(v); // Devuelve el número
        } catch (Exception e) { // Si el texto no es un número válido
            return def; // Devuelve el valor por defecto
        }
    }
}
