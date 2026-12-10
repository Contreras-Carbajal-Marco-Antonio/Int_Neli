(function () { // Función que se ejecuta sola (aísla las variables)
    "use strict"; // Modo estricto de JavaScript

    if (window.__sigouamInicializado) return; // Si el script ya se cargó, no lo vuelve a iniciar
    window.__sigouamInicializado = true; // Marca que ya se inició

    let ultimoAccionConsultorio = ""; // Último botón presionado en el consultorio

    function parseDoc(html) { // Convierte texto HTML en un documento
        return new DOMParser().parseFromString(html, "text/html"); // Usa el lector de HTML del navegador
    }

    // Si el servidor responde 401 la sesión expiró: regresa al login
    function revisarSesion(resp) { // Revisa si la sesión expiró
        if (resp.status === 401) { // Si el servidor respondió 401
            window.location.href = "login.jsp"; // Manda al usuario al login
            throw new Error("Sesión expirada"); // Detiene lo que se estaba haciendo
        }
    }

    async function fetchHtmlDoc(url) { // Pide una página al servidor y la convierte en documento
        const resp = await fetch(url, { // Hace la petición
            headers: { "X-Requested-With": "XMLHttpRequest" }, // Avisa al servidor que es AJAX
            cache: "no-store" // No usa la caché del navegador
        });
        revisarSesion(resp); // Revisa si la sesión expiró
        const html = await resp.text(); // Lee el HTML de la respuesta
        return parseDoc(html); // Lo convierte en documento
    }

    function syncChrome(doc) { // Actualiza el encabezado y el pie con los datos nuevos
        const atendidosNuevo = doc.getElementById("headerAtendidos"); // Contador de atendidos en la página nueva
        const atendidosActual = document.getElementById("headerAtendidos"); // Contador de atendidos en la página actual
        if (atendidosNuevo && atendidosActual) { // Si existen ambos
            atendidosActual.textContent = atendidosNuevo.textContent; // Copia el valor nuevo
        }

        const pendientesNuevo = doc.getElementById("footerPendientes"); // Recetas pendientes en la página nueva
        const pendientesActual = document.getElementById("footerPendientes"); // Recetas pendientes en la página actual
        if (pendientesNuevo && pendientesActual) { // Si existen ambos
            pendientesActual.textContent = pendientesNuevo.textContent; // Copia el valor nuevo
        }

        const tabsNuevas = doc.querySelectorAll(".tabs a"); // Pestañas de la página nueva
        const tabsActuales = document.querySelectorAll(".tabs a"); // Pestañas de la página actual
        if (tabsNuevas.length === tabsActuales.length) { // Si hay las mismas pestañas
            tabsActuales.forEach(function (tab, idx) { // Recorre cada pestaña
                tab.className = tabsNuevas[idx].className; // Copia cuál está activa
            });
        }
    }

    async function cargarVista(url, pushHistory) { // Cambia de vista sin recargar toda la página
        if (pushHistory === undefined) pushHistory = true; // Por defecto guarda la URL en el historial
        const doc = await fetchHtmlDoc(url); // Pide la vista al servidor
        const nuevoContenido = doc.getElementById("vistaContenido"); // Contenido de la vista nueva
        const contenedor = document.getElementById("vistaContenido"); // Contenedor de la página actual
        if (nuevoContenido && contenedor) { // Si existen ambos
            contenedor.innerHTML = nuevoContenido.innerHTML; // Reemplaza el contenido
        }
        syncChrome(doc); // Actualiza encabezado y pie
        if (pushHistory) { // Si se debe guardar en el historial
            window.history.pushState({}, "", url); // Cambia la URL del navegador
        }
        inicializarVista(); // Activa los eventos de la vista nueva
    }

    async function postFormAjax(url, params) { // Envía un formulario por AJAX y regresa el JSON
        const resp = await fetch(url, { // Hace la petición
            method: "POST", // Método POST
            headers: { // Encabezados
                "X-Requested-With": "XMLHttpRequest", // Avisa al servidor que es AJAX
                "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8" // Datos de formulario en UTF-8
            },
            body: params.toString() // Datos del formulario
        });
        revisarSesion(resp); // Revisa si la sesión expiró
        let data; // Respuesta en JSON
        try { // Intenta leerla
            data = await resp.json(); // Convierte la respuesta a objeto
        } catch (e) { // Si no es JSON
            data = { exito: false, mensaje: "Respuesta inesperada del servidor." }; // Arma un error genérico
        }
        return { ok: resp.ok, data: data }; // Devuelve si salió bien y los datos
    }

    function mostrarMensaje(el, exito, texto) { // Muestra un mensaje de éxito o error
        if (!el) return; // Si no existe el elemento no hace nada
        el.style.display = "block"; // Lo hace visible
        el.className = exito ? "mensaje-exito" : "mensaje-error"; // Verde si es éxito, rojo si es error
        el.textContent = texto; // Pone el texto
    }

    function ocultarMensaje(el) { // Oculta un mensaje
        if (!el) return; // Si no existe el elemento no hace nada
        el.style.display = "none"; // Lo oculta
        el.textContent = ""; // Borra el texto
    }

    async function ejecutarConBloqueo(boton, tarea) { // Ejecuta una tarea bloqueando el botón (evita doble clic)
        if (boton && boton.dataset.ocupado === "1") return; // Si el botón ya está ocupado no hace nada
        const estabaDeshabilitado = boton ? boton.disabled : false; // Guarda si ya estaba deshabilitado
        if (boton) { // Si hay botón
            boton.dataset.ocupado = "1"; // Lo marca como ocupado
            boton.disabled = true; // Lo deshabilita
        }
        try { // Intenta ejecutar la tarea
            await tarea(); // Espera a que termine
        } finally { // Al terminar (bien o mal)
            if (boton) { // Si hay botón
                delete boton.dataset.ocupado; // Quita la marca de ocupado
                boton.disabled = estabaDeshabilitado; // Regresa su estado original
            }
        }
    }

    // ===================== Consultorio Médico =====================

    function actualizarCamposIndicacion() { // Muestra los campos según el tipo de indicación
        const selectTipo = document.getElementById("selectTipoIndicacion"); // Lista de tipos
        if (!selectTipo) return; // Si no existe no hace nada

        const tipo = selectTipo.value; // Tipo elegido
        const camposMed = document.getElementById("camposMedicamento"); // Campos de medicamento
        const camposDiag = document.getElementById("camposDiagnostico"); // Campos de diagnóstico
        const camposEst = document.getElementById("camposEstudio"); // Campos de estudio

        if (camposMed) camposMed.style.display = tipo === "medicamento" ? "block" : "none"; // Muestra los de medicamento si corresponde
        if (camposDiag) camposDiag.style.display = tipo === "diagnostico" ? "block" : "none"; // Muestra los de diagnóstico si corresponde
        if (camposEst) camposEst.style.display = tipo === "estudio" ? "block" : "none"; // Muestra los de estudio si corresponde

        ocultarMensaje(document.getElementById("errorAgregarAccion")); // Oculta el error anterior
    }

    function validarDosisJS(dosis) { // Valida la dosis (igual que el servidor)
        const valor = (dosis || "").trim(); // Texto sin espacios en los extremos
        if (!valor) { // Si está vacía
            return "La dosis es obligatoria."; // Error de dosis obligatoria
        }
        if (/(^|\s)-\s*\d/.test(valor)) { // Si tiene un número negativo
            return "La dosis debe tener una cantidad válida mayor que cero."; // Error de dosis negativa
        }
        if (!/^[0-9a-zA-ZáéíóúÁÉÍÓÚüÜñÑ\s.,/%°µ()-]+$/.test(valor)) { // Si tiene caracteres no permitidos
            return "La dosis contiene caracteres no válidos. Usa números y unidades de medición (ej. 500 mg)."; // Error de caracteres inválidos
        }
        const coincidencia = valor.match(/\d+(?:[.,]\d+)?/); // Busca el primer número
        if (!coincidencia) { // Si no hay número
            return "La dosis debe incluir una cantidad numérica mayor que cero (ej. 500 mg)."; // Error de número obligatorio
        }
        const numero = parseFloat(coincidencia[0].replace(",", ".")); // Convierte el número aceptando coma decimal
        if (isNaN(numero) || numero <= 0) { // Si no es número o es cero
            return "La dosis debe ser mayor que cero."; // Error de dosis en cero
        }
        return null; // Dosis válida
    }

    function validarIndicacionActiva(form) { // Valida la indicación que se está capturando
        const selectTipo = form.querySelector("#selectTipoIndicacion"); // Lista de tipos
        const tipo = selectTipo ? selectTipo.value : "medicamento"; // Tipo elegido (medicamento por defecto)

        if (tipo === "medicamento") { // Si es medicamento
            const selectMed = form.querySelector("#selectMedicamento"); // Lista de medicamentos
            const inputDosis = form.querySelector("#inputDosis"); // Campo de dosis
            const inputFrec = form.querySelector("#inputFrecuencia"); // Campo de frecuencia
            const inputCant = form.querySelector("#inputCantidad"); // Campo de cantidad

            if (!selectMed || !selectMed.value.trim()) { // Si no eligió medicamento
                return "Debes seleccionar un medicamento."; // Error de medicamento obligatorio
            }
            const errDosis = validarDosisJS(inputDosis ? inputDosis.value : ""); // Valida la dosis
            if (errDosis) { // Si es inválida
                return errDosis; // Devuelve el error
            }
            if (!inputFrec || !inputFrec.value.trim()) { // Si falta la frecuencia
                return "La frecuencia es obligatoria."; // Error de frecuencia obligatoria
            }
            const cantVal = inputCant ? inputCant.value.trim() : ""; // Cantidad escrita
            if ((inputCant && inputCant.validity && inputCant.validity.badInput) || !/^[1-9]\d*$/.test(cantVal)) { // Si no es un entero positivo
                return "La cantidad debe ser un número entero positivo mayor a cero."; // Error de cantidad inválida
            }
            return null; // Indicación válida
        }

        if (tipo === "diagnostico") { // Si es diagnóstico
            const diag = form.querySelector("#inputDiagnostico"); // Campo del diagnóstico
            if (!diag || !diag.value.trim()) { // Si está vacío
                return "El campo de diagnóstico no debe estar vacío."; // Error de diagnóstico vacío
            }
            return null; // Indicación válida
        }

        if (tipo === "estudio") { // Si es estudio
            const est = form.querySelector("#inputEstudio"); // Campo del estudio
            if (!est || !est.value.trim()) { // Si está vacío
                return "El campo de estudio no debe estar vacío."; // Error de estudio vacío
            }
            return null; // Indicación válida
        }

        return "Tipo de indicación no válido."; // Cualquier otro tipo es inválido
    }

    function hayEntradaPendienteConsultorio(form) { // Revisa si quedó una indicación escrita sin agregar
        const selectTipo = form.querySelector("#selectTipoIndicacion"); // Lista de tipos
        const tipo = selectTipo ? selectTipo.value : "medicamento"; // Tipo elegido

        if (tipo === "diagnostico") { // Si es diagnóstico
            const diag = form.querySelector("#inputDiagnostico"); // Campo del diagnóstico
            return !!(diag && diag.value.trim()); // true si tiene texto
        }
        if (tipo === "estudio") { // Si es estudio
            const est = form.querySelector("#inputEstudio"); // Campo del estudio
            return !!(est && est.value.trim()); // true si tiene texto
        }
        const selectMed = form.querySelector("#selectMedicamento"); // Lista de medicamentos
        const inputDosis = form.querySelector("#inputDosis"); // Campo de dosis
        const inputFrec = form.querySelector("#inputFrecuencia"); // Campo de frecuencia
        const inputCant = form.querySelector("#inputCantidad"); // Campo de cantidad
        const cantVal = inputCant ? inputCant.value.trim() : ""; // Cantidad escrita
        return !!( // true si hay algo escrito
            (selectMed && selectMed.value.trim()) || // Eligió medicamento
            (inputDosis && inputDosis.value.trim()) || // o escribió dosis
            (inputFrec && inputFrec.value.trim()) || // o escribió frecuencia
            (inputCant && inputCant.validity && inputCant.validity.badInput) || // o la cantidad no es válida
            (cantVal !== "" && cantVal !== "1") // o cambió la cantidad de 1
        );
    }

    function limpiarCamposIndicacion(form) { // Limpia los campos de la indicación
        const selectMed = form.querySelector("#selectMedicamento"); // Lista de medicamentos
        const inputDosis = form.querySelector("#inputDosis"); // Campo de dosis
        const inputFrec = form.querySelector("#inputFrecuencia"); // Campo de frecuencia
        const inputCant = form.querySelector("#inputCantidad"); // Campo de cantidad
        const inputDiag = form.querySelector("#inputDiagnostico"); // Campo de diagnóstico
        const inputEst = form.querySelector("#inputEstudio"); // Campo de estudio

        if (selectMed) selectMed.value = ""; // Quita el medicamento elegido
        if (inputDosis) inputDosis.value = ""; // Borra la dosis
        if (inputFrec) inputFrec.value = ""; // Borra la frecuencia
        if (inputCant) inputCant.value = "1"; // Regresa la cantidad a 1
        if (inputDiag) inputDiag.value = ""; // Borra el diagnóstico
        if (inputEst) inputEst.value = ""; // Borra el estudio
    }

    async function refrescarListaAccionesConsultorio() { // Actualiza la lista de indicaciones sin recargar
        const doc = await fetchHtmlDoc("index.jsp?vista=consultorio"); // Pide la vista del consultorio
        const listaNueva = doc.getElementById("listaAccionesConsultorio"); // Lista nueva
        const listaActual = document.getElementById("listaAccionesConsultorio"); // Lista actual
        if (listaNueva && listaActual) { // Si existen ambas
            listaActual.innerHTML = listaNueva.innerHTML; // Reemplaza la lista
        }
        const btnDeshacerNuevo = doc.getElementById("btnDeshacerAccion"); // Botón deshacer nuevo
        const btnDeshacerActual = document.getElementById("btnDeshacerAccion"); // Botón deshacer actual
        if (btnDeshacerNuevo && btnDeshacerActual) { // Si existen ambos
            btnDeshacerActual.disabled = btnDeshacerNuevo.disabled; // Copia si está habilitado
        }
        const selectMedNuevo = doc.getElementById("selectMedicamento"); // Lista de medicamentos nueva
        const selectMedActual = document.getElementById("selectMedicamento"); // Lista de medicamentos actual
        if (selectMedNuevo && selectMedActual) { // Si existen ambas
            const valorPrevio = selectMedActual.value; // Guarda el medicamento elegido
            selectMedActual.innerHTML = selectMedNuevo.innerHTML; // Reemplaza las opciones (existencias actualizadas)
            if (valorPrevio && selectMedActual.querySelector('option[value="' + CSS.escape(valorPrevio) + '"]')) { // Si el medicamento elegido sigue en la lista
                selectMedActual.value = valorPrevio; // Lo vuelve a seleccionar
            }
        }
        syncChrome(doc); // Actualiza encabezado y pie
    }

    async function manejarSubmitConsultorio(form, submitter) { // Maneja los botones del formulario del consultorio
        const accion = (submitter && submitter.value) || ultimoAccionConsultorio || "guardar_borrador"; // Acción del botón presionado
        const errorAgregarEl = document.getElementById("errorAgregarAccion"); // Mensaje de error al agregar
        const msgConsultorioEl = document.getElementById("mensajeConsultorio"); // Mensaje general del consultorio

        ocultarMensaje(errorAgregarEl); // Oculta el error anterior
        ocultarMensaje(msgConsultorioEl); // Oculta el mensaje anterior

        if (accion === "agregar_accion") { // Si se presionó Añadir
            const errInd = validarIndicacionActiva(form); // Valida la indicación
            if (errInd) { // Si es inválida
                mostrarMensaje(errorAgregarEl, false, errInd); // Muestra el error
                return; // No envía nada
            }

            await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
                const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
                datos.set("accion", "agregar_accion"); // Indica la acción
                try { // Intenta enviar
                    const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                    if (!data.exito) { // Si el servidor rechazó
                        mostrarMensaje(errorAgregarEl, false, data.mensaje); // Muestra su mensaje
                        return; // Termina
                    }
                    await refrescarListaAccionesConsultorio(); // Actualiza la lista de indicaciones
                    limpiarCamposIndicacion(form); // Limpia los campos
                    ocultarMensaje(errorAgregarEl); // Oculta el error
                } catch (e) { // Si falló la conexión
                    mostrarMensaje(errorAgregarEl, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
                }
            });
            return; // Termina
        }

        if (accion === "deshacer") { // Si se presionó Deshacer
            await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
                const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
                datos.set("accion", "deshacer"); // Indica la acción
                try { // Intenta enviar
                    const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                    if (!data.exito) { // Si el servidor rechazó
                        mostrarMensaje(msgConsultorioEl, false, data.mensaje); // Muestra su mensaje
                        return; // Termina
                    }
                    await refrescarListaAccionesConsultorio(); // Actualiza la lista de indicaciones
                } catch (e) { // Si falló la conexión
                    mostrarMensaje(msgConsultorioEl, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
                }
            });
            return; // Termina
        }

        if (accion === "guardar_borrador") { // Si se presionó Guardar borrador
            await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
                const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
                datos.set("accion", "guardar_borrador"); // Indica la acción
                try { // Intenta enviar
                    const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                    mostrarMensaje(msgConsultorioEl, !!data.exito, data.mensaje); // Muestra el mensaje del servidor
                } catch (e) { // Si falló la conexión
                    mostrarMensaje(msgConsultorioEl, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
                }
            });
            return; // Termina
        }

        if (accion === "finalizar") { // Si se presionó Finalizar
            const errores = []; // Lista de errores
            const sintomas = form.querySelector("#inputSintomas"); // Campo de síntomas
            const signos = form.querySelector("#inputSignos"); // Campo de signos vitales
            const antecedentes = form.querySelector("#inputAntecedentes"); // Campo de antecedentes

            if (!sintomas || !sintomas.value.trim()) { // Si faltan los síntomas
                errores.push("La sintomatología es obligatoria."); // Agrega el error
            }
            if (!signos || !signos.value.trim()) { // Si faltan los signos vitales
                errores.push("Los signos vitales son obligatorios."); // Agrega el error
            }
            if (!antecedentes || !antecedentes.value.trim()) { // Si faltan los antecedentes
                errores.push("Los antecedentes son obligatorios."); // Agrega el error
            }

            const listaAcciones = document.getElementById("listaAccionesConsultorio"); // Lista de indicaciones en pantalla
            const tieneAccionesPrevias = listaAcciones // true si ya hay indicaciones
                ? listaAcciones.querySelectorAll(".item-receta").length > 0 // Cuenta las indicaciones
                : false; // Si no hay lista, no hay indicaciones

            if (!tieneAccionesPrevias || hayEntradaPendienteConsultorio(form)) { // Si no hay indicaciones o quedó una escrita
                const errInd = validarIndicacionActiva(form); // La valida
                if (errInd) { // Si es inválida
                    errores.push(errInd); // Agrega el error
                }
            }

            if (errores.length > 0) { // Si hubo errores
                mostrarMensaje(msgConsultorioEl, false, errores.join(" ")); // Los muestra todos juntos
                return; // No envía nada
            }

            await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
                const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
                datos.set("accion", "finalizar"); // Indica la acción
                try { // Intenta enviar
                    const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                    if (!data.exito) { // Si el servidor rechazó
                        mostrarMensaje(msgConsultorioEl, false, data.mensaje); // Muestra su mensaje
                        return; // Termina
                    }
                    await cargarVista("index.jsp?vista=consultorio", false); // Recarga la vista del consultorio
                    const msgPost = document.getElementById("mensajeConsultorio"); // Mensaje de la vista nueva
                    mostrarMensaje(msgPost, true, data.mensaje); // Muestra el mensaje de éxito
                } catch (e) { // Si falló la conexión
                    mostrarMensaje(msgConsultorioEl, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
                }
            });
        }
    }

    // ===================== Triage y Otros Módulos =====================

    function validarNombreTriageJS(nombre) { // Valida el nombre del paciente (igual que el servidor)
        const valor = (nombre || "").trim(); // Texto sin espacios en los extremos
        if (!valor) { // Si está vacío
            return "El nombre del paciente es obligatorio."; // Error de nombre obligatorio
        }
        if (valor.length > 120) { // Si es demasiado largo
            return "El nombre del paciente no debe exceder 120 caracteres."; // Error de largo máximo
        }
        if (!/^[\p{L}]+(?:(?:\s+|-)[\p{L}]+)*$/u.test(valor)) { // Si tiene números o símbolos
            return "El nombre no puede contener números ni símbolos."; // Error de caracteres inválidos
        }
        return null; // Nombre válido
    }

    function validarEdadTriageJS(inputEdad) { // Valida la edad del paciente
        if (!inputEdad) { // Si no existe el campo
            return "La edad del paciente es obligatoria."; // Error de edad obligatoria
        }
        if (inputEdad.validity && inputEdad.validity.badInput) { // Si el navegador detectó un valor inválido
            return "La edad debe ser un número entero válido (sin letras ni decimales)."; // Error de número inválido
        }
        const valor = (inputEdad.value || "").trim(); // Edad escrita
        if (!valor) { // Si está vacía
            return "La edad del paciente es obligatoria."; // Error de edad obligatoria
        }
        if (!/^-?\d+$/.test(valor)) { // Si no es un número entero
            return "La edad debe ser un número entero válido (sin letras ni decimales)."; // Error de número inválido
        }
        const edad = parseInt(valor, 10); // Convierte la edad a número
        if (isNaN(edad) || edad < 1 || edad > 120) { // Si está fuera del rango
            return "La edad debe ser un número entero entre 1 y 120 años."; // Error del rango permitido
        }
        return null; // Edad válida
    }

    function validarMotivoTriageJS(motivo) { // Valida el motivo de consulta
        const valor = (motivo || "").trim(); // Texto sin espacios en los extremos
        if (!valor) { // Si está vacío
            return "El motivo de consulta del paciente es obligatorio."; // Error de motivo obligatorio
        }
        if (valor.length > 120) { // Si es demasiado largo
            return "El motivo de consulta del paciente no debe exceder 120 caracteres."; // Error de largo máximo
        }
        if (!/^[\p{L}]+(?:(?:\s+|-)[\p{L}]+)*$/u.test(valor)) { // Si tiene números o símbolos
            return "El motivo de consulta no puede contener números ni símbolos."; // Error de caracteres inválidos
        }
        return null; // Motivo válido
    }

    function validarFormularioTriageJS(form) { // Valida todo el formulario de triage
        const inputNombre = form.querySelector("#inputNombreTriage"); // Campo del nombre
        const inputEdad = form.querySelector("#inputEdadTriage"); // Campo de la edad
        const selectGenero = form.querySelector("#selectGeneroTriage"); // Lista de géneros
        const inputMotivo = form.querySelector("#inputMotivoTriage"); // Campo del motivo

        const errNombre = validarNombreTriageJS(inputNombre ? inputNombre.value : ""); // Valida el nombre
        if (errNombre) return errNombre; // Si es inválido devuelve el error

        const errEdad = validarEdadTriageJS(inputEdad); // Valida la edad
        if (errEdad) return errEdad; // Si es inválida devuelve el error

        const errMotivo = validarMotivoTriageJS(inputMotivo ? inputMotivo.value : ""); // Valida el motivo
        if (errMotivo) return errMotivo; // Si es inválido devuelve el error

        if (!selectGenero || !selectGenero.value.trim()) { // Si no eligió género
            return "El género es obligatorio."; // Error de género obligatorio
        }
        if (!inputMotivo || !inputMotivo.value.trim()) { // Si falta el motivo
            return "El motivo de consulta es obligatorio."; // Error de motivo obligatorio
        }
        return null; // Formulario válido
    }

    async function manejarSubmitTriage(form, submitter) { // Envía el registro o la edición de un paciente
        const msgEl = document.getElementById("mensajeTriage"); // Mensaje del formulario
        ocultarMensaje(msgEl); // Oculta el mensaje anterior

        const errValidacion = validarFormularioTriageJS(form); // Valida el formulario
        if (errValidacion) { // Si es inválido
            mostrarMensaje(msgEl, false, errValidacion); // Muestra el error
            return; // No envía nada
        }

        await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
            const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
            try { // Intenta enviar
                const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                if (!data.exito) { // Si el servidor rechazó
                    mostrarMensaje(msgEl, false, data.mensaje); // Muestra su mensaje
                    return; // Termina
                }
                const urlLimpia = "index.jsp?vista=triage"; // URL de triage sin el parámetro de edición
                await cargarVista(urlLimpia, false); // Recarga la vista de triage
                window.history.replaceState({}, "", urlLimpia); // Cambia la URL del navegador
                mostrarMensaje(document.getElementById("mensajeTriage"), true, data.mensaje); // Muestra el mensaje de éxito
            } catch (e) { // Si falló la conexión
                mostrarMensaje(msgEl, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
            }
        });
    }

    async function manejarSubmitLlamarSiguiente(form, submitter, vistaDestino, mensajeId) { // Llama al siguiente paciente en triage o atender
        const msgEl = document.getElementById(mensajeId); // Mensaje de llamar paciente
        ocultarMensaje(msgEl); // Oculta el mensaje anterior

        await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
            const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
            try { // Intenta enviar
                const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                if (!data.exito) { // Si el servidor rechazó
                    mostrarMensaje(msgEl, false, data.mensaje); // Muestra su mensaje
                    return; // Termina
                }
                await cargarVista("index.jsp?vista=" + vistaDestino, false); // Recarga la vista correspondiente
                mostrarMensaje(document.getElementById(mensajeId), true, data.mensaje); // Muestra el mensaje de éxito
            } catch (e) { // Si falló la conexión
                mostrarMensaje(msgEl, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
            }
        });
    }

    async function manejarSubmitEliminarTriage(form, submitter) { // Elimina un paciente de la cola
        if (!confirm("¿Eliminar paciente de la cola?")) return; // Pide confirmación; si cancela no hace nada
        await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
            const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
            try { // Intenta enviar
                const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                await cargarVista("index.jsp?vista=triage", false); // Recarga la vista de triage
                mostrarMensaje(document.getElementById("mensajeLlamarTriage"), !!data.exito, data.mensaje); // Muestra el mensaje del servidor
            } catch (e) { // Si falló la conexión
                mostrarMensaje(document.getElementById("mensajeLlamarTriage"), false, "No se pudo conectar con el servidor."); // Muestra error de conexión
            }
        });
    }

    async function manejarSubmitHistorial(form, submitter) { // Retira la consulta del tope del historial
        if (!confirm("¿Retirar la consulta del tope para reevaluarla?")) return; // Pide confirmación; si cancela no hace nada
        const msgEl = document.getElementById("mensajeHistorial"); // Mensaje del historial
        await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
            const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
            try { // Intenta enviar
                const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                if (!data.exito) { // Si el servidor rechazó
                    mostrarMensaje(msgEl, false, data.mensaje); // Muestra su mensaje
                    return; // Termina
                }
                await cargarVista("index.jsp?vista=historial", false); // Recarga la vista del historial
                mostrarMensaje(document.getElementById("mensajeHistorial"), true, data.mensaje); // Muestra el mensaje de éxito
            } catch (e) { // Si falló la conexión
                mostrarMensaje(msgEl, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
            }
        });
    }

    async function manejarSubmitFarmacia(form, submitter) { // Despacha la receta en farmacia
        const msgEl = document.getElementById("mensajeFarmacia"); // Mensaje de farmacia
        await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
            const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
            try { // Intenta enviar
                const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                if (!data.exito) { // Si el servidor rechazó
                    mostrarMensaje(msgEl, false, data.mensaje); // Muestra su mensaje
                    return; // Termina
                }
                await cargarVista("index.jsp?vista=farmacia", false); // Recarga la vista de farmacia
                mostrarMensaje(document.getElementById("mensajeFarmacia"), true, data.mensaje); // Muestra el mensaje de éxito
            } catch (e) { // Si falló la conexión
                mostrarMensaje(msgEl, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
            }
        });
    }

    async function actualizarTablaAdmin() { // Actualiza el resumen y la tabla de administración
        const urlActual = window.location.pathname + window.location.search; // URL actual (con búsqueda y orden)
        const doc = await fetchHtmlDoc(urlActual); // Pide la página al servidor
        const resumenNuevo = doc.getElementById("resumenMedicamentos"); // Resumen nuevo
        const tablaNueva = doc.getElementById("tablaMedicamentos"); // Tabla nueva
        if (resumenNuevo && document.getElementById("resumenMedicamentos")) { // Si existen ambos resúmenes
            document.getElementById("resumenMedicamentos").innerHTML = resumenNuevo.innerHTML; // Reemplaza el resumen
        }
        if (tablaNueva && document.getElementById("tablaMedicamentos")) { // Si existen ambas tablas
            document.getElementById("tablaMedicamentos").innerHTML = tablaNueva.innerHTML; // Reemplaza la tabla
        }
        syncChrome(doc); // Actualiza encabezado y pie
    }

    async function buscarCatalogoAdmin(url) { // Busca u ordena el catálogo sin recargar
        const doc = await fetchHtmlDoc(url); // Pide la página al servidor
        const resultadosNuevos = doc.getElementById("resultadosCatalogo"); // Resultados nuevos
        const resultadosActuales = document.getElementById("resultadosCatalogo"); // Resultados actuales
        if (resultadosNuevos && resultadosActuales) { // Si existen ambos
            resultadosActuales.innerHTML = resultadosNuevos.innerHTML; // Reemplaza los resultados
        }

        const resumenNuevo = doc.querySelector("#tablaMedicamentos .dato-box[style*='margin-top:10px']"); // Texto de resultados nuevo
        const resumenActual = document.querySelector("#tablaMedicamentos .dato-box[style*='margin-top:10px']"); // Texto de resultados actual
        if (resumenActual) { // Si ya había texto
            if (resumenNuevo) { // Si hay texto nuevo
                resumenActual.innerHTML = resumenNuevo.innerHTML; // Lo reemplaza
            } else { // Si ya no hay búsqueda
                resumenActual.remove(); // Lo quita
            }
        } else if (resumenNuevo && resultadosActuales) { // Si no había texto pero ahora sí
            resultadosActuales.insertAdjacentHTML("beforebegin", resumenNuevo.outerHTML); // Lo agrega antes de los resultados
        }

        const limpiarActual = document.getElementById("limpiarBusqueda"); // Enlace Limpiar actual
        const limpiarNuevo = doc.getElementById("limpiarBusqueda"); // Enlace Limpiar nuevo
        if (limpiarActual && limpiarNuevo) { // Si existen ambos
            limpiarActual.style.display = limpiarNuevo.style.display; // Copia si está visible
        }
    }

    async function manejarSubmitMedicamento(form, submitter) { // Guarda un medicamento nuevo o editado
        const mensaje = document.getElementById("mensajeMedicamento"); // Mensaje del formulario
        await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
            const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
            try { // Intenta enviar
                const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                mostrarMensaje(mensaje, !!data.exito, data.mensaje); // Muestra el mensaje del servidor

                if (data.exito) { // Si salió bien
                    await actualizarTablaAdmin(); // Actualiza la tabla
                    form.querySelector('[name="nombre"]').value = ""; // Borra el nombre
                    form.querySelector('[name="cantidad"]').value = "0"; // Regresa la cantidad a 0
                    form.querySelector('[name="categoria"]').value = ""; // Borra la categoría
                    form.querySelector('[name="caducidad"]').value = ""; // Borra la caducidad
                    form.querySelector('[name="accion"]').value = "crear"; // Regresa el formulario a modo crear

                    const idInput = form.querySelector('[name="id"]'); // Campo del id (solo existe al editar)
                    if (idInput) idInput.remove(); // Si existe lo quita

                    const titulo = document.getElementById("tituloFormulario"); // Título del formulario
                    if (titulo) titulo.textContent = "Nuevo medicamento"; // Regresa el título a nuevo

                    const btnGuardar = document.getElementById("botonGuardar"); // Botón de guardar
                    if (btnGuardar) btnGuardar.textContent = "Guardar medicamento"; // Regresa el texto del botón

                    const cancelar = document.getElementById("cancelarEdicion"); // Botón cancelar edición
                    if (cancelar) cancelar.remove(); // Si existe lo quita

                    const url = new URL(window.location.href); // URL actual
                    url.searchParams.delete("edit"); // Quita el parámetro de edición
                    window.history.replaceState({}, "", url); // Cambia la URL del navegador
                }
            } catch (e) { // Si falló la conexión
                mostrarMensaje(mensaje, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
            }
        });
    }

    async function manejarSubmitEliminarMedicamento(form, submitter) { // Elimina un medicamento
        if (!confirm("¿Eliminar medicamento?")) return; // Pide confirmación; si cancela no hace nada
        const mensaje = document.getElementById("mensajeMedicamento"); // Mensaje del formulario
        await ejecutarConBloqueo(submitter, async function () { // Bloquea el botón mientras se envía
            const datos = new URLSearchParams(new FormData(form)); // Toma los datos del formulario
            try { // Intenta enviar
                const { data } = await postFormAjax(form.action, datos); // Envía al servidor
                if (data.exito) { // Si salió bien
                    await actualizarTablaAdmin(); // Actualiza la tabla
                }
                mostrarMensaje(mensaje, !!data.exito, data.mensaje); // Muestra el mensaje del servidor
            } catch (e) { // Si falló la conexión
                mostrarMensaje(mensaje, false, "No se pudo conectar con el servidor. Intenta más tarde."); // Muestra error de conexión
            }
        });
    }

    // ===================== Inicialización y Delegación Global =====================

    function inicializarVista() { // Prepara la vista recién cargada
        actualizarCamposIndicacion(); // Muestra los campos de la indicación correcta
    }

    document.addEventListener("click", async function (event) { // Escucha todos los clics de la página
        const btnConsultorio = event.target.closest('#formConsultorio button[name="accion"]'); // Botón del formulario del consultorio
        if (btnConsultorio) { // Si se presionó uno
            ultimoAccionConsultorio = btnConsultorio.value; // Guarda qué botón fue
            return; // Termina
        }

        const limpiar = event.target.closest("#limpiarBusqueda"); // Enlace Limpiar búsqueda
        if (limpiar) { // Si se presionó
            event.preventDefault(); // Evita que recargue la página
            try { // Intenta limpiar
                await buscarCatalogoAdmin(limpiar.href); // Vuelve a cargar el catálogo sin búsqueda
                const formBuscar = document.getElementById("formBuscarCatalogo"); // Formulario de búsqueda
                if (formBuscar) { // Si existe
                    formBuscar.querySelector('[name="buscar"]').value = ""; // Borra el texto buscado
                }
                limpiar.style.display = "none"; // Oculta el enlace Limpiar
                window.history.pushState({}, "", limpiar.href); // Cambia la URL del navegador
            } catch (e) { // Si falló
                mostrarMensaje(document.getElementById("mensajeMedicamento"), false, "No se pudo limpiar la búsqueda."); // Muestra el error
            }
            return; // Termina
        }

        const enlace = event.target.closest('a[href*="index.jsp"]'); // Enlace a otra vista del sistema
        if (enlace && !event.ctrlKey && !event.metaKey && !event.shiftKey && !event.altKey) { // Si es un clic normal (sin Ctrl, Shift, etc.)
            event.preventDefault(); // Evita que recargue la página
            try { // Intenta cargar la vista por AJAX
                await cargarVista(enlace.getAttribute("href"), true); // Carga la vista nueva
            } catch (e) { // Si falla
                window.location.href = enlace.getAttribute("href"); // Abre la página de forma normal
            }
        }
    });

    document.addEventListener("keydown", function (event) { // Escucha las teclas presionadas
        const inputEntero = event.target.closest("#inputCantidad, #inputEdadTriage"); // Campo de cantidad o edad
        if (!inputEntero) return; // Si no es uno de esos campos no hace nada

        if (event.ctrlKey || event.metaKey || event.altKey) return; // Permite atajos como Ctrl+C
        const permitidas = [ // Teclas de control permitidas
            "Backspace", "Delete", "Tab", "Enter", "Escape", // Borrar, tabulador, Enter y Escape
            "ArrowLeft", "ArrowRight", "ArrowUp", "ArrowDown", "Home", "End" // Flechas, inicio y fin
        ];
        if (permitidas.indexOf(event.key) !== -1) return; // Si es una tecla permitida la deja pasar
        if (!/^\d$/.test(event.key)) { // Si no es un dígito
            event.preventDefault(); // Bloquea la tecla
        }
    });

    document.addEventListener("paste", function (event) { // Escucha cuando se pega texto
        const inputEntero = event.target.closest("#inputCantidad, #inputEdadTriage"); // Campo de cantidad o edad
        if (!inputEntero || !event.clipboardData) return; // Si no es uno de esos campos no hace nada

        const textoPegado = event.clipboardData.getData("text") || ""; // Texto pegado
        if (!/^\d+$/.test(textoPegado.trim())) { // Si no son solo dígitos
            event.preventDefault(); // Bloquea el pegado
        }
    });

    document.addEventListener("input", function (event) { // Escucha cuando cambia el texto de un campo
        const inputEntero = event.target.closest("#inputCantidad, #inputEdadTriage"); // Campo de cantidad o edad
        if (!inputEntero) return; // Si no es uno de esos campos no hace nada

        const limpio = inputEntero.value.replace(/\D+/g, ""); // Quita todo lo que no sea dígito
        if (inputEntero.value !== limpio) { // Si había otros caracteres
            inputEntero.value = limpio; // Deja solo los dígitos
        }
    });

    document.addEventListener("change", async function (event) { // Escucha los cambios en listas desplegables
        if (event.target.matches("#selectTipoIndicacion")) { // Si cambió el tipo de indicación
            actualizarCamposIndicacion(); // Muestra los campos correctos
            return; // Termina
        }

        if (event.target.matches("#selectOrdenFarmacia")) { // Si cambió el orden del inventario de farmacia
            const url = "index.jsp?vista=farmacia&inv=1&orden=" + encodeURIComponent(event.target.value); // URL con el orden elegido
            try { // Intenta cargar
                await cargarVista(url, true); // Carga el inventario ordenado
            } catch (e) { // Si falló
                mostrarMensaje(document.getElementById("mensajeFarmacia"), false, "No se pudo ordenar el inventario."); // Muestra el error
            }
            return; // Termina
        }

        const formOrdenAdmin = event.target.closest("#formOrden"); // Formulario de orden de administración
        if (formOrdenAdmin) { // Si cambió algo del orden
            const datos = new URLSearchParams(new FormData(formOrdenAdmin)); // Toma el orden y la dirección
            const formBuscar = document.getElementById("formBuscarCatalogo"); // Formulario de búsqueda
            if (formBuscar) { // Si existe
                const textoBuscar = formBuscar.querySelector('[name="buscar"]').value; // Texto buscado
                if (textoBuscar.trim() !== "") { // Si hay texto
                    datos.set("buscar", textoBuscar); // Lo agrega a la URL
                }
            }
            const url = formOrdenAdmin.action + "?" + datos.toString(); // URL con orden y búsqueda
            try { // Intenta cargar
                await buscarCatalogoAdmin(url); // Carga el catálogo ordenado
                window.history.pushState({}, "", url); // Cambia la URL del navegador
            } catch (e) { // Si falló
                mostrarMensaje(document.getElementById("mensajeMedicamento"), false, "No se pudo cambiar el orden."); // Muestra el error
            }
        }
    });

    document.addEventListener("submit", async function (event) { // Escucha el envío de todos los formularios
        const form = event.target; // Formulario enviado

        if (form.matches("#formConsultorio")) { // Si es el del consultorio
            event.preventDefault(); // Evita que recargue la página
            await manejarSubmitConsultorio(form, event.submitter); // Lo maneja por AJAX
            return; // Termina
        }

        if (form.matches("#formTriage")) { // Si es el de triage
            event.preventDefault(); // Evita que recargue la página
            await manejarSubmitTriage(form, event.submitter); // Lo maneja por AJAX
            return; // Termina
        }

        if (form.matches(".formEliminarTriage")) { // Si es eliminar paciente
            event.preventDefault(); // Evita que recargue la página
            await manejarSubmitEliminarTriage(form, event.submitter); // Lo maneja por AJAX
            return; // Termina
        }

        if (form.matches("#formLlamarSiguiente")) { // Si es llamar paciente desde triage
            event.preventDefault(); // Evita que recargue la página
            await manejarSubmitLlamarSiguiente(form, event.submitter, "triage", "mensajeLlamarTriage"); // Lo maneja por AJAX
            return; // Termina
        }

        if (form.matches("#formLlamarAtender")) { // Si es llamar paciente desde atender (doctor)
            event.preventDefault(); // Evita que recargue la página
            await manejarSubmitLlamarSiguiente(form, event.submitter, "atender", "mensajeAtender"); // Lo maneja por AJAX
            return; // Termina
        }

        if (form.matches("#formRetirarHistorial")) { // Si es retirar del historial
            event.preventDefault(); // Evita que recargue la página
            await manejarSubmitHistorial(form, event.submitter); // Lo maneja por AJAX
            return; // Termina
        }

        if (form.matches("#formDespacharReceta")) { // Si es despachar receta
            event.preventDefault(); // Evita que recargue la página
            await manejarSubmitFarmacia(form, event.submitter); // Lo maneja por AJAX
            return; // Termina
        }

        if (form.matches("#formMedicamento")) { // Si es guardar medicamento
            event.preventDefault(); // Evita que recargue la página
            await manejarSubmitMedicamento(form, event.submitter); // Lo maneja por AJAX
            return; // Termina
        }

        if (form.matches(".formEliminarMedicamento")) { // Si es eliminar medicamento
            event.preventDefault(); // Evita que recargue la página
            await manejarSubmitEliminarMedicamento(form, event.submitter); // Lo maneja por AJAX
            return; // Termina
        }

        if (form.matches("#formBuscarCatalogo")) { // Si es buscar en el catálogo
            event.preventDefault(); // Evita que recargue la página
            const datos = new URLSearchParams(new FormData(form)); // Toma el texto buscado
            const formOrden = document.getElementById("formOrden"); // Formulario de orden
            if (formOrden) { // Si existe
                const ordenVal = formOrden.querySelector('[name="orden"]').value; // Orden elegido
                const dirVal = formOrden.querySelector('[name="dir"]').value; // Dirección elegida
                if (ordenVal) datos.set("orden", ordenVal); // Agrega el orden
                if (dirVal) datos.set("dir", dirVal); // Agrega la dirección
            }
            const url = form.action + "?" + datos.toString(); // URL con búsqueda y orden
            try { // Intenta buscar
                await buscarCatalogoAdmin(url); // Carga los resultados
                window.history.pushState({}, "", url); // Cambia la URL del navegador
            } catch (e) { // Si falló
                mostrarMensaje(document.getElementById("mensajeMedicamento"), false, "No se pudo realizar la búsqueda."); // Muestra el error
            }
        }
    });

    window.addEventListener("popstate", function () { // Cuando se usan los botones atrás/adelante
        cargarVista(window.location.href, false).catch(function () {}); // Carga la vista de esa URL
    });

    document.addEventListener("DOMContentLoaded", function () { // Cuando la página termina de cargar
        inicializarVista(); // Prepara la vista
    });
})(); // Ejecuta la función de inmediato
