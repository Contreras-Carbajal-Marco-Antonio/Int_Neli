package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.*; // Importa modelos y estructuras propias
import mx.edu.utez.int_nelida.bd.BdException; // Error al leer de la BD
import mx.edu.utez.int_nelida.bd.ConsultaDao; // Consultas e indicaciones en la BD

import java.io.IOException; // Excepción de entrada/salida
import java.sql.SQLException; // Error de base de datos
import java.util.ArrayList; // Lista dinámica de Java
import java.util.LinkedHashMap; // Mapa que respeta el orden de inserción
import java.util.List; // Interfaz de lista
import java.util.Map; // Interfaz de mapa (llave -> valor)
import java.util.regex.Matcher; // Busca coincidencias de una expresión regular
import java.util.regex.Pattern; // Expresiones regulares para validar textos

@WebServlet(name = "ConsultorioServlet", urlPatterns = "/consultorio") // Atiende las peticiones a /consultorio
public class ConsultorioServlet extends HttpServlet { // Servlet que maneja la consulta médica

    private static final Pattern PATRON_ENTERO_POSITIVO = Pattern.compile("^[1-9]\\d*$"); // Número entero mayor que cero
    private static final Pattern PATRON_CARACTERES_DOSIS = Pattern.compile("^[0-9a-zA-ZáéíóúÁÉÍÓÚüÜñÑ\\s.,/%°µ()-]+$"); // Caracteres permitidos en la dosis (números, letras y unidades)
    private static final Pattern PATRON_NUMERO = Pattern.compile("\\d+(?:[.,]\\d+)?"); // Primer número de la dosis (con decimales opcionales)
    private static final Pattern PATRON_NEGATIVO = Pattern.compile("(^|\\s)-\\s*\\d"); // Detecta un número negativo

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = trim(request.getParameter("accion")); // Lee la acción enviada por el formulario
        String error = null; // Mensaje de error (null si todo sale bien)
        String mensajeExito = "Operación realizada correctamente."; // Mensaje que se muestra si sale bien

        synchronized (SigouamStore.obtenerLock(getServletContext())) { // Bloquea el sistema para que dos peticiones no choquen
          try { // Las acciones leen y guardan en la BD
            switch (accion) { // Decide qué hacer según la acción
                case "agregar_accion": // Agregar diagnóstico/estudio/medicamento
                    error = agregarAccion(request); // Agrega una indicación a la pila
                    mensajeExito = "Indicación añadida correctamente."; // Mensaje de éxito
                    break; // Sale del switch
                case "deshacer": // Deshacer la última acción
                    deshacer(request); // Quita la última indicación
                    mensajeExito = "Última indicación retirada."; // Mensaje de éxito
                    break; // Sale del switch
                case "guardar_borrador": // Guardar sin finalizar
                    guardarBorrador(request); // Guarda los campos clínicos
                    mensajeExito = "Borrador guardado correctamente."; // Mensaje de éxito
                    break; // Sale del switch
                case "finalizar": // Terminar la consulta
                    ResultadoFinalizacion res = finalizar(request); // Intenta finalizar la consulta
                    error = res.error; // Guarda el error (si hubo)
                    mensajeExito = res.mensajeExito; // Mensaje de éxito
                    break; // Sale del switch
                default: // Acción desconocida
                    error = "La acción solicitada no es válida."; // Mensaje de acción inválida
                    break; // Sale del switch
            }
          } catch (SQLException | BdException e) { // Si la BD falló
            log("Error de base de datos en consultorio (" + accion + ")", e); // Guarda el detalle en el log de Tomcat
            error = "No se pudo guardar en la base de datos. Inténtalo de nuevo."; // Mensaje para el usuario
          } finally { // Siempre
            SigouamStore.invalidar(); // Lo siguiente que se lea vendrá fresco de la BD
          }
        }

        if (SigouamStore.esAjax(request)) { // Si la petición vino por AJAX
            if (error != null) { // Si hubo error
                SigouamStore.responderJson(response, false, error); // Responde JSON con el error (400)
            } else { // Si salió bien
                SigouamStore.responderJson(response, true, mensajeExito); // Responde JSON con el mensaje de éxito
            }
            return; // Termina sin redirigir
        }

        if (error != null) { // Si hubo error
            request.getSession().setAttribute("errorConsultorio", error); // Lo guarda en la sesión para mostrarlo en la vista
        }
        String vista = ("finalizar".equals(accion) && error == null) ? "historial" : "consultorio"; // Al finalizar bien va al historial; si no, se queda en el consultorio
        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=" + vista); // Redirige a la vista elegida
    }

    private String agregarAccion(HttpServletRequest request) throws SQLException { // Registra una nueva acción clínica
        Paciente enAtencion = SigouamStore.pacienteEnAtencion(getServletContext()); // Paciente en consulta
        if (enAtencion == null) return "No hay un paciente en atención."; // Si no hay paciente devuelve error

        Consulta consulta = guardarCamposClinicos(request); // Guarda lo escrito en los campos clínicos
        if (consulta == null) return "No se encontró la consulta en curso."; // Sin consulta no hay dónde agregar

        ResultadoIndicacion validacion = validarYConstruirIndicacion(request, false); // Valida y arma la indicación
        if (validacion.error != null) { // Si hay error
            return validacion.error; // Lo devuelve
        }

        ConsultaDao.agregarAccion(consulta.getId(), validacion.accion); // La guarda en la BD (le asigna su id)
        SigouamStore.deshacer(getServletContext()).push(validacion.accion); // La mete a la pila (para poder deshacer)
        return null; // Sin error
    }

    private void deshacer(HttpServletRequest request) throws SQLException { // Quita la última acción registrada
        Consulta consulta = guardarCamposClinicos(request); // Guarda lo escrito en los campos clínicos
        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext()); // Pila de indicaciones
        if (consulta != null && !pila.isEmpty()) { // Si tiene indicaciones
            pila.pop(); // Quita la última
            ConsultaDao.eliminarUltimaAccion(consulta.getId()); // Y la borra de la BD
        }
    }

    private void guardarBorrador(HttpServletRequest request) throws SQLException { // Guarda la consulta sin finalizarla
        guardarCamposClinicos(request); // Guarda lo escrito en los campos clínicos
    }

    private ResultadoFinalizacion finalizar(HttpServletRequest request) throws SQLException { // Cierra la consulta actual
        Paciente paciente = SigouamStore.pacienteEnAtencion(getServletContext()); // Paciente en consulta
        if (paciente == null) { // Si no hay paciente
            return new ResultadoFinalizacion("No hay un paciente en atención para finalizar.", null); // Devuelve error
        }

        Consulta consulta = guardarCamposClinicos(request); // Guarda lo escrito en los campos clínicos
        if (consulta == null) { // Si no existe la consulta en curso
            return new ResultadoFinalizacion("No se encontró la consulta en curso.", null); // Devuelve error
        }

        List<String> errores = new ArrayList<>(); // Lista de errores encontrados
        String sintomas = trim(request.getParameter("sintomas")); // Síntomas escritos
        String signos = trim(request.getParameter("signos")); // Signos vitales escritos
        String antecedentes = trim(request.getParameter("antecedentes")); // Antecedentes escritos

        if (sintomas.isEmpty()) { // Si faltan los síntomas
            errores.add("La sintomatología es obligatoria."); // Agrega el error
        }
        if (signos.isEmpty()) { // Si faltan los signos vitales
            errores.add("Los signos vitales son obligatorios."); // Agrega el error
        }
        if (antecedentes.isEmpty()) { // Si faltan los antecedentes
            errores.add("Los antecedentes son obligatorios."); // Agrega el error
        }

        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext()); // Pila de indicaciones
        boolean tieneAccionesPrevias = !pila.isEmpty(); // true si ya agregó indicaciones
        boolean tieneEntradaPendiente = hayEntradaPendienteIndicacion(request); // true si dejó una indicación escrita sin agregar

        AccionClinica accionPendiente = null; // Indicación escrita sin agregar (si es válida)
        if (!tieneAccionesPrevias || tieneEntradaPendiente) { // Si no hay indicaciones o quedó una escrita
            ResultadoIndicacion resInd = validarYConstruirIndicacion(request, true); // La valida
            if (resInd.error != null) { // Si es inválida
                errores.add(resInd.error); // Agrega el error
            } else { // Si es válida
                accionPendiente = resInd.accion; // La guarda para agregarla
            }
        }

        if (!errores.isEmpty()) { // Si hubo errores
            return new ResultadoFinalizacion(String.join(" ", errores), null); // Los devuelve todos juntos
        }

        // Reunir acciones en orden cronológico y verificar nuevamente existencias de todos los medicamentos
        Lista<AccionClinica> acciones = new Lista<>(); // Lista final de indicaciones
        AccionClinica[] ordenadas = pila.aArregloCronologico(new AccionClinica[0]); // Indicaciones de la pila en orden de captura
        for (AccionClinica a : ordenadas) { // Recorre cada una
            acciones.agregar(a); // La agrega a la lista
        }
        if (accionPendiente != null) { // Si quedó una indicación escrita
            acciones.agregar(accionPendiente); // La agrega a la lista (la BD le asigna su id al finalizar)
        }

        // Revalidación final de existencias en backend antes de emitir receta
        Map<String, Integer> totalesPorMedicamento = new LinkedHashMap<>(); // Total pedido de cada medicamento
        for (int i = 0; i < acciones.tamanio(); i++) { // Recorre las indicaciones
            AccionClinica a = acciones.obtener(i); // Indicación actual
            if (a.esMedicamento()) { // Si es un medicamento
                String clave = a.getDescripcion(); // Su nombre es la llave
                totalesPorMedicamento.put(clave, // Suma la cantidad pedida
                        totalesPorMedicamento.getOrDefault(clave, 0) + Math.max(1, a.getCantidad())); // (mínimo 1) a lo que ya llevaba
            }
        }

        for (Map.Entry<String, Integer> entry : totalesPorMedicamento.entrySet()) { // Revisa cada medicamento recetado
            String nombreMed = entry.getKey(); // Nombre del medicamento
            int solicitado = entry.getValue(); // Cantidad total pedida
            Medicamento med = SigouamStore.buscarMedicamentoPorNombre(getServletContext(), nombreMed); // Lo busca en el catálogo
            int disponible = (med == null) ? 0 : Math.max(0, med.getCantidad()); // Existencias disponibles (0 si no existe)
            if (med == null || disponible <= 0 || solicitado > disponible) { // Si no existe, está agotado o no alcanza
                return new ResultadoFinalizacion( // Devuelve el error
                        "No hay suficientes existencias de " + nombreMed + ". Disponibles: " // Mensaje con el medicamento que falta
                                + disponible + (disponible == 1 ? " unidad." : " unidades."), // Unidades disponibles en singular o plural
                        null // Sin mensaje de éxito
                );
            }
        }

        consulta.setAcciones(acciones); // Guarda las indicaciones
        consulta.setPaciente(paciente); // Guarda el paciente

        // Solo medicamentos van a farmacia
        Lista<AccionClinica> itemsReceta = new Lista<>(); // Medicamentos que van a la receta
        for (int i = 0; i < acciones.tamanio(); i++) { // Recorre las indicaciones
            AccionClinica a = acciones.obtener(i); // Indicación actual
            if (a.esMedicamento()) { // Si es un medicamento
                itemsReceta.agregar(a); // Lo agrega a la receta
            }
        }

        // En la BD, todo junto: cierra la consulta (entra a la pila del historial y cuenta como atendido),
        // el paciente sale del consultorio y, si hay medicamentos, la receta entra a la cola de farmacia
        String errorBd = ConsultaDao.finalizar(consulta, paciente, accionPendiente, itemsReceta.tamanio() > 0); // Una sola transacción
        if (errorBd != null) { // Si otra computadora ya la había finalizado
            return new ResultadoFinalizacion(errorBd, null); // Devuelve el error
        }
        pila.vaciar(); // Vacía la pila de indicaciones

        String msg = itemsReceta.tamanio() > 0 // Elige el mensaje de éxito
                ? "Consulta finalizada y enviada a farmacia correctamente." // Si hubo receta
                : "Consulta finalizada correctamente."; // Si no hubo receta
        return new ResultadoFinalizacion(null, msg); // Devuelve éxito
    }

    private boolean hayEntradaPendienteIndicacion(HttpServletRequest request) { // Revisa si el doctor dejó una indicación escrita sin agregar
        String tipo = trim(request.getParameter("tipo")); // Tipo de indicación elegido
        if ("diagnostico".equals(tipo)) { // Si es diagnóstico
            return !trim(request.getParameter("diagnosticoTexto")).isEmpty() // Hay algo escrito en el diagnóstico
                    || !trim(request.getParameter("descripcion")).isEmpty(); // o en la descripción
        }
        if ("estudio".equals(tipo)) { // Si es estudio
            return !trim(request.getParameter("estudioTexto")).isEmpty() // Hay algo escrito en el estudio
                    || !trim(request.getParameter("descripcion")).isEmpty(); // o en la descripción
        }
        String medId = trim(request.getParameter("medicamentoId")); // Medicamento elegido
        String desc = trim(request.getParameter("descripcion")); // Descripción escrita
        String dosis = trim(request.getParameter("dosis")); // Dosis escrita
        String frecuencia = trim(request.getParameter("frecuencia")); // Frecuencia escrita
        String cantidad = trim(request.getParameter("cantidad")); // Cantidad escrita
        return !medId.isEmpty() || !desc.isEmpty() || !dosis.isEmpty() // Hay algo escrito en algún campo
                || !frecuencia.isEmpty() || (!cantidad.isEmpty() && !"1".equals(cantidad)); // (la cantidad 1 es el valor por defecto, no cuenta)
    }

    private ResultadoIndicacion validarYConstruirIndicacion(HttpServletRequest request, boolean soloMostrarPrimerError) { // Valida los campos y arma la indicación
        String tipo = trim(request.getParameter("tipo")); // Tipo de indicación
        if (tipo.isEmpty()) tipo = "medicamento"; // Si no viene, es medicamento

        if ("medicamento".equals(tipo)) { // Si es medicamento
            String medIdStr = trim(request.getParameter("medicamentoId")); // Id del medicamento elegido
            String descFallback = trim(request.getParameter("descripcion")); // Nombre escrito (por si no viene el id)
            String dosis = trim(request.getParameter("dosis")); // Dosis
            String frecuencia = trim(request.getParameter("frecuencia")); // Frecuencia
            String cantidadTexto = trim(request.getParameter("cantidad")); // Cantidad en texto

            Medicamento med = null; // Medicamento encontrado
            if (!medIdStr.isEmpty()) { // Si viene el id
                int medId = parseInt(medIdStr, -1); // Lo convierte a número
                if (medId >= 0) { // Si es válido
                    med = SigouamStore.buscarMedicamentoPorId(getServletContext(), medId); // Busca el medicamento por id
                }
            } else if (!descFallback.isEmpty()) { // Si no hay id pero sí nombre
                med = SigouamStore.buscarMedicamentoPorNombre(getServletContext(), descFallback); // Busca el medicamento por nombre
            }

            if (medIdStr.isEmpty() && descFallback.isEmpty()) { // Si no eligió nada
                return ResultadoIndicacion.error("Debes seleccionar un medicamento."); // Error de medicamento obligatorio
            }
            if (med == null) { // Si no existe
                return ResultadoIndicacion.error("El medicamento seleccionado no existe en el catálogo."); // Error de medicamento inexistente
            }
            if (med.getCantidad() <= 0) { // Si no tiene existencias
                return ResultadoIndicacion.error("El medicamento seleccionado está agotado (0 existencias)."); // Error de medicamento agotado
            }

            String errDosis = validarDosis(dosis); // Valida la dosis
            if (errDosis != null) { // Si es inválida
                return ResultadoIndicacion.error(errDosis); // Devuelve el error
            }

            if (frecuencia.isEmpty()) { // Si falta la frecuencia
                return ResultadoIndicacion.error("La frecuencia es obligatoria."); // Error de frecuencia obligatoria
            }

            if (cantidadTexto.isEmpty() || !PATRON_ENTERO_POSITIVO.matcher(cantidadTexto).matches()) { // Si la cantidad no es un entero positivo
                return ResultadoIndicacion.error("La cantidad debe ser un número entero positivo mayor a cero."); // Error de cantidad inválida
            }
            int cantidad = Integer.parseInt(cantidadTexto); // Convierte la cantidad a número

            int yaEnReceta = calcularCantidadEnPila(med.getNombre()); // Cantidad de este medicamento que ya está en la receta
            int disponiblesRestantes = Math.max(0, med.getCantidad() - yaEnReceta); // Existencias que quedan para esta receta
            if (cantidad + yaEnReceta > med.getCantidad()) { // Si no alcanza
                String unidad = (disponiblesRestantes == 1) ? " unidad." : " unidades."; // Unidad en singular o plural
                String extra = yaEnReceta > 0 ? " (Ya en receta: " + yaEnReceta + ")" : ""; // Aviso de lo que ya estaba en la receta
                return ResultadoIndicacion.error( // Devuelve el error
                        "No hay suficientes existencias de este medicamento. Disponibles: " // Mensaje de existencias insuficientes
                                + disponiblesRestantes + unidad + extra // con lo que queda disponible
                );
            }

            return ResultadoIndicacion.ok(new AccionClinica(0, "medicamento", med.getNombre(), dosis, frecuencia, cantidad)); // Indicación de medicamento válida
        }

        if ("diagnostico".equals(tipo)) { // Si es diagnóstico
            String diagnostico = trim(request.getParameter("diagnosticoTexto")); // Texto del diagnóstico
            if (diagnostico.isEmpty()) { // Si está vacío
                diagnostico = trim(request.getParameter("descripcion")); // Usa la descripción
            }
            if (diagnostico.isEmpty()) { // Si sigue vacío
                return ResultadoIndicacion.error("El campo de diagnóstico no debe estar vacío."); // Error de diagnóstico vacío
            }
            return ResultadoIndicacion.ok(new AccionClinica(0, "diagnostico", diagnostico, "", "", 0)); // Indicación de diagnóstico válida
        }

        if ("estudio".equals(tipo)) { // Si es estudio
            String estudio = trim(request.getParameter("estudioTexto")); // Texto del estudio
            if (estudio.isEmpty()) { // Si está vacío
                estudio = trim(request.getParameter("descripcion")); // Usa la descripción
            }
            if (estudio.isEmpty()) { // Si sigue vacío
                return ResultadoIndicacion.error("El campo de estudio no debe estar vacío."); // Error de estudio vacío
            }
            return ResultadoIndicacion.ok(new AccionClinica(0, "estudio", estudio, "", "", 0)); // Indicación de estudio válida
        }

        return ResultadoIndicacion.error("Tipo de indicación no válido."); // Cualquier otro tipo es inválido
    }

    private int calcularCantidadEnPila(String nombreMedicamento) { // Suma lo que ya se recetó de un medicamento
        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext()); // Pila de indicaciones
        AccionClinica[] actuales = pila.aArregloCronologico(new AccionClinica[0]); // Indicaciones en orden de captura
        int suma = 0; // Acumulador
        for (AccionClinica a : actuales) { // Recorre cada indicación
            if (a.esMedicamento() && a.getDescripcion() != null // Si es un medicamento con nombre
                    && a.getDescripcion().equalsIgnoreCase(nombreMedicamento)) { // y es el mismo medicamento
                suma += Math.max(0, a.getCantidad()); // Suma su cantidad
            }
        }
        return suma; // Devuelve el total
    }

    public static String validarDosis(String dosis) { // Valida la dosis escrita
        String valor = trim(dosis); // Quita espacios
        if (valor.isEmpty()) { // Si está vacía
            return "La dosis es obligatoria."; // Error de dosis obligatoria
        }
        if (PATRON_NEGATIVO.matcher(valor).find()) { // Si tiene un número negativo
            return "La dosis debe tener una cantidad válida mayor que cero."; // Error de dosis negativa
        }
        if (!PATRON_CARACTERES_DOSIS.matcher(valor).matches()) { // Si tiene caracteres no permitidos
            return "La dosis contiene caracteres no válidos. Usa números y unidades de medición (ej. 500 mg)."; // Error de caracteres inválidos
        }
        Matcher m = PATRON_NUMERO.matcher(valor); // Busca el primer número
        if (!m.find()) { // Si no hay número
            return "La dosis debe incluir una cantidad numérica mayor que cero (ej. 500 mg)."; // Error de número obligatorio
        }
        try { // Intenta convertir el número
            double numero = Double.parseDouble(m.group().replace(',', '.')); // Lo convierte aceptando coma o punto decimal
            if (numero <= 0) { // Si es cero
                return "La dosis debe ser mayor que cero."; // Error de dosis en cero
            }
        } catch (NumberFormatException e) { // Si no es un número válido
            return "La dosis no tiene una cantidad numérica válida."; // Error de número inválido
        }
        return null; // Dosis válida
    }

    /** Copia los campos del formulario a la consulta en curso y los guarda en la BD. Devuelve la consulta (o null si no hay). */
    private Consulta guardarCamposClinicos(HttpServletRequest request) throws SQLException { // Copia los campos del formulario al borrador
        Consulta consulta = SigouamStore.consultaBorrador(getServletContext()); // Consulta en borrador
        if (consulta == null) { // Si no existe
            Paciente p = SigouamStore.pacienteEnAtencion(getServletContext()); // Paciente en consulta
            if (p == null) return null; // Si no hay paciente no guarda nada
            ConsultaDao.crearBorrador(p); // Crea la consulta en borrador en la BD
            SigouamStore.invalidar(); // Olvida lo leído para volver a leerla
            consulta = SigouamStore.consultaBorrador(getServletContext()); // La lee ya con su id
            if (consulta == null) return null; // No debería pasar
        }
        String sintomas = trimONull(request.getParameter("sintomas")); // Síntomas escritos
        String antecedentes = trimONull(request.getParameter("antecedentes")); // Antecedentes escritos
        String observaciones = trimONull(request.getParameter("observaciones")); // Observaciones escritas
        String signos = trimONull(request.getParameter("signos")); // Signos vitales escritos
        if (sintomas != null) consulta.setSintomas(sintomas); // Si vienen los síntomas los guarda
        if (antecedentes != null) consulta.setAntecedentes(antecedentes); // Si vienen los antecedentes los guarda
        if (observaciones != null) consulta.setObservaciones(observaciones); // Si vienen las observaciones las guarda
        if (signos != null) consulta.setSignosVitales(signos); // Si vienen los signos vitales los guarda
        ConsultaDao.actualizarCampos(consulta.getId(), sintomas, signos, antecedentes, observaciones); // Los guarda en la BD (null = no cambiar)
        return consulta; // Devuelve la consulta en curso
    }

    private static String trimONull(String v) { // Quita espacios, pero respeta null (campo que no se envió)
        return v == null ? null : v.trim(); // null se queda null
    }

    private static String trim(String v) { // Quita espacios de un texto
        return v == null ? "" : v.trim(); // Si es null regresa vacío; si no, sin espacios en los extremos
    }

    private static int parseInt(String v, int def) { // Convierte texto a número con valor por defecto
        try { // Intenta convertir
            return Integer.parseInt(v); // Devuelve el número
        } catch (Exception e) { // Si no es número
            return def; // Devuelve el valor por defecto
        }
    }

    private static final class ResultadoIndicacion { // Resultado de validar una indicación
        final AccionClinica accion; // Indicación armada (si es válida)
        final String error; // Error (null si es válida)

        private ResultadoIndicacion(AccionClinica accion, String error) { // Constructor privado
            this.accion = accion; // Guarda la indicación
            this.error = error; // Guarda el error
        }

        static ResultadoIndicacion ok(AccionClinica accion) { // Crea un resultado válido
            return new ResultadoIndicacion(accion, null); // Con indicación y sin error
        }

        static ResultadoIndicacion error(String error) { // Crea un resultado con error
            return new ResultadoIndicacion(null, error); // Sin indicación y con error
        }
    }

    private static final class ResultadoFinalizacion { // Resultado de finalizar la consulta
        final String error; // Error (null si salió bien)
        final String mensajeExito; // Mensaje de éxito

        ResultadoFinalizacion(String error, String mensajeExito) { // Constructor del resultado
            this.error = error; // Guarda el error
            this.mensajeExito = mensajeExito; // Guarda el mensaje
        }
    }
}
