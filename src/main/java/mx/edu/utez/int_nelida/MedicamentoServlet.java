package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.Lista; // Estructura lista enlazada
import mx.edu.utez.int_nelida.Adicionales.Medicamento; // Modelo de medicamento
import mx.edu.utez.int_nelida.bd.BdException; // Error al leer de la BD
import mx.edu.utez.int_nelida.bd.MedicamentoDao; // Inventario en la BD

import java.io.IOException; // Excepción de entrada/salida
import java.sql.SQLException; // Error de base de datos
import java.time.LocalDate; // Fecha sin hora
import java.time.format.DateTimeParseException; // Error al leer una fecha inválida

@WebServlet(name = "MedicamentoServlet", urlPatterns = "/medicamento") // Atiende las peticiones a /medicamento
public class MedicamentoServlet extends HttpServlet { // Servlet del CRUD de medicamentos

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        if (accion == null) accion = ""; // Evita null para el switch
                
        String error = null; // Mensaje de error (null si todo sale bien)

        synchronized (SigouamStore.obtenerLock(getServletContext())) { // Bloquea el sistema para que dos peticiones no choquen
            try { // Las acciones leen y guardan en la BD
                switch (accion) { // Decide qué hacer según la acción
                    case "crear": // Alta de medicamento
                        error = crear(request); // Crea el medicamento
                        break; // Sale del switch
                    case "actualizar": // Edición de medicamento
                        error = actualizar(request); // Actualiza el medicamento
                        break; // Sale del switch
                    case "eliminar": // Baja de medicamento
                        error = eliminar(request); // Elimina el medicamento
                        break; // Sale del switch
                    default: // Acción desconocida
                        error = "La acción solicitada no es válida."; // Mensaje de acción inválida
                        break; // No hace nada
                }
            } catch (SQLException | BdException e) { // Si la BD falló
                log("Error de base de datos en inventario (" + accion + ")", e); // Guarda el detalle en el log de Tomcat
                error = "No se pudo guardar en la base de datos. Inténtalo de nuevo."; // Mensaje para el usuario
            } finally { // Siempre
                SigouamStore.invalidar(); // Lo siguiente que se lea vendrá fresco de la BD
            }
        }

        // Comprobar si la petición viene de Fetch API.
        if (SigouamStore.esAjax(request)) { // Si la petición vino por AJAX
            if (error != null) { // Si hubo error
                SigouamStore.responderJson(response, false, error); // Responde JSON con el error (400)
            } else { // Si salió bien
                String okMsg = "eliminar".equals(accion) // Elige el mensaje según la acción
                        ? "Medicamento eliminado correctamente." // Mensaje al eliminar
                        : "Medicamento guardado correctamente."; // Mensaje al crear o actualizar
                SigouamStore.responderJson(response, true, okMsg); // Responde JSON con el mensaje de éxito
            }
            return; // Termina sin redirigir
        }

        // Si no es AJAX, conservar el comportamiento anterior.
        if (error != null) { // Si hubo error
            request.getSession().setAttribute("errorMedicamento", error); // Lo guarda en la sesión para mostrarlo en la vista
        }
        response.sendRedirect( // Regresa a la vista
                request.getContextPath() + "/index.jsp?vista=admin" // de administración
        );
    }

    private String crear(HttpServletRequest request) throws SQLException { // Agrega un medicamento al catálogo
        String nombre = trim(request.getParameter("nombre")); // Lee el nombre
        String categoria = trim(request.getParameter("categoria")); // Lee la categoría
        String caducidad = trim(request.getParameter("caducidad")); // Lee la caducidad
        String cantidadTexto = trim(request.getParameter("cantidad")); // Lee la cantidad

        String error = validarDatos(nombre, categoria, caducidad, cantidadTexto); // Valida los datos del formulario

        if (error != null) return error; // Si hay error lo devuelve

        int cantidad = Integer.parseInt(cantidadTexto); // Convierte la cantidad a número

        Medicamento m = new Medicamento( // Crea el medicamento
                0, nombre, cantidad, categoria, caducidad // con los datos del formulario (la BD le da el id)
        );

        MedicamentoDao.insertar(m); // Lo guarda en la BD: queda al final del catálogo (id más alto)

        return null; // Sin error
    }

    private String actualizar(HttpServletRequest request) throws SQLException { // Modifica un medicamento existente
        int id = parseInt(request.getParameter("id"), -1); // Lee el id (-1 si no es válido)
        int idx = SigouamStore.indiceMedicamento(getServletContext(), id); // Busca su posición con búsqueda binaria
        if (idx < 0) return "No se encontró el medicamento que deseas actualizar."; // Si no existe, no hace nada

        Lista<Medicamento> lista = SigouamStore.medicamentos(getServletContext()); // Obtiene el catálogo
        Medicamento m = lista.obtener(idx); // Obtiene el medicamento a editar

        String nombre = trim(request.getParameter("nombre")); // Lee el nuevo nombre
        String categoria = trim(request.getParameter("categoria")); // Lee la nueva categoría
        String caducidad = trim(request.getParameter("caducidad")); // Lee la nueva caducidad
        String cantidadTexto = trim(request.getParameter("cantidad")); // Lee la cantidad (o conserva la actual)

        String error = validarDatos(nombre, categoria, caducidad, cantidadTexto); // Valida los datos del formulario

        if (error != null) return error; // Si hay error lo devuelve

        int cantidad = Integer.parseInt(cantidadTexto); // Convierte la cantidad a número

        m.setNombre(nombre); // Actualiza el nombre
        m.setCategoria(categoria); // Actualiza la categoría
        m.setCaducidad(caducidad); // Actualiza la caducidad
        m.setCantidad(cantidad); // Actualiza la cantidad

        if (!MedicamentoDao.actualizar(m)) { // Guarda los cambios en la BD
            return "No se encontró el medicamento que deseas actualizar."; // Otra computadora lo eliminó
        }
        lista.reemplazar(idx, m); // Reemplaza el medicamento en su posición

        return null; // Sin error
    }

    private String validarDatos(String nombre, String categoria, // Valida los datos de un medicamento
                                String caducidad, String cantidadTexto) { // Recibe caducidad y cantidad en texto

        // Validar nombre.
        if (nombre.isEmpty()) { // Si el nombre está vacío
            return "El nombre del medicamento es obligatorio."; // Mensaje de nombre obligatorio
        }

        if (nombre.matches(".*\\d.*")) { // Si el nombre tiene números
            return "El nombre del medicamento no debe contener números."; // Mensaje de nombre inválido
        }

        // Validar categoría.
        if (categoria.isEmpty()) { // Si la categoría está vacía
            return "La categoría del medicamento es obligatoria."; // Mensaje de categoría obligatoria
        }

        if (categoria.matches(".*\\d.*")) { // Si la categoría tiene números
            return "La categoría no debe contener números."; // Mensaje de categoría inválida
        }

        // Validar fecha de caducidad.
        if (caducidad.isEmpty()) { // Si la caducidad está vacía
            return "La fecha de caducidad es obligatoria."; // Mensaje de caducidad obligatoria
        }

        try { // Intenta leer la fecha
            LocalDate fecha = LocalDate.parse(caducidad); // Convierte el texto AAAA-MM-DD a fecha

            if (fecha.isBefore(LocalDate.now())) { // Si la fecha ya pasó
                return "La fecha de caducidad no puede ser anterior a la fecha actual."; // Mensaje de medicamento caducado
            }

        } catch (DateTimeParseException e) { // Si la fecha no es válida
            return "La fecha de caducidad no tiene un formato válido."; // Mensaje de formato inválido
        }

        // Validar cantidad.
        if (cantidadTexto.isEmpty()) { // Si la cantidad está vacía
            return "La cantidad es obligatoria."; // Mensaje de cantidad obligatoria
        }

        try { // Intenta leer la cantidad
            int cantidad = Integer.parseInt(cantidadTexto); // Convierte el texto a número

            if (cantidad < 0) { // Si es negativa
                return "La cantidad debe ser mayor o igual a 0."; // Mensaje de cantidad inválida
            }

        } catch (NumberFormatException e) { // Si no es un número entero
            return "La cantidad debe ser un número entero mayor o igual a 0."; // Mensaje de cantidad inválida
        }

        return null; // Todos los datos son válidos
    }

    private String eliminar(HttpServletRequest request) throws SQLException { // Elimina un medicamento del catálogo
        int id = parseInt(request.getParameter("id"), -1); // Lee el id (-1 si no es válido)
        int idx = SigouamStore.indiceMedicamento(getServletContext(), id); // Busca su posición
        if (idx >= 0 && MedicamentoDao.eliminar(id)) { // Si existe, lo marca como eliminado en la BD
            SigouamStore.medicamentos(getServletContext()).eliminarEn(idx); // Lo elimina de la lista
            return null; // Sin error: se eliminó
        }
        return "No se encontró el medicamento a eliminar."; // No se encontró el medicamento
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
