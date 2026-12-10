(function () {
    "use strict";

    if (window.__sigouamInicializado) return;
    window.__sigouamInicializado = true;

    let ultimoAccionConsultorio = "";

    function parseDoc(html) {
        return new DOMParser().parseFromString(html, "text/html");
    }

    async function fetchHtmlDoc(url) {
        const resp = await fetch(url, {
            headers: { "X-Requested-With": "XMLHttpRequest" },
            cache: "no-store"
        });
        const html = await resp.text();
        return parseDoc(html);
    }

    function syncChrome(doc) {
        const atendidosNuevo = doc.getElementById("headerAtendidos");
        const atendidosActual = document.getElementById("headerAtendidos");
        if (atendidosNuevo && atendidosActual) {
            atendidosActual.textContent = atendidosNuevo.textContent;
        }

        const pendientesNuevo = doc.getElementById("footerPendientes");
        const pendientesActual = document.getElementById("footerPendientes");
        if (pendientesNuevo && pendientesActual) {
            pendientesActual.textContent = pendientesNuevo.textContent;
        }

        const tabsNuevas = doc.querySelectorAll(".tabs a");
        const tabsActuales = document.querySelectorAll(".tabs a");
        if (tabsNuevas.length === tabsActuales.length) {
            tabsActuales.forEach(function (tab, idx) {
                tab.className = tabsNuevas[idx].className;
            });
        }
    }

    async function cargarVista(url, pushHistory) {
        if (pushHistory === undefined) pushHistory = true;
        const doc = await fetchHtmlDoc(url);
        const nuevoContenido = doc.getElementById("vistaContenido");
        const contenedor = document.getElementById("vistaContenido");
        if (nuevoContenido && contenedor) {
            contenedor.innerHTML = nuevoContenido.innerHTML;
        }
        syncChrome(doc);
        if (pushHistory) {
            window.history.pushState({}, "", url);
        }
        inicializarVista();
    }

    async function postFormAjax(url, params) {
        const resp = await fetch(url, {
            method: "POST",
            headers: {
                "X-Requested-With": "XMLHttpRequest",
                "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8"
            },
            body: params.toString()
        });
        let data;
        try {
            data = await resp.json();
        } catch (e) {
            data = { exito: false, mensaje: "Respuesta inesperada del servidor." };
        }
        return { ok: resp.ok, data: data };
    }

    function mostrarMensaje(el, exito, texto) {
        if (!el) return;
        el.style.display = "block";
        el.className = exito ? "mensaje-exito" : "mensaje-error";
        el.textContent = texto;
    }

    function ocultarMensaje(el) {
        if (!el) return;
        el.style.display = "none";
        el.textContent = "";
    }

    async function ejecutarConBloqueo(boton, tarea) {
        if (boton && boton.dataset.ocupado === "1") return;
        const estabaDeshabilitado = boton ? boton.disabled : false;
        if (boton) {
            boton.dataset.ocupado = "1";
            boton.disabled = true;
        }
        try {
            await tarea();
        } finally {
            if (boton) {
                delete boton.dataset.ocupado;
                boton.disabled = estabaDeshabilitado;
            }
        }
    }

    // ===================== Consultorio Médico =====================

    function actualizarCamposIndicacion() {
        const selectTipo = document.getElementById("selectTipoIndicacion");
        if (!selectTipo) return;

        const tipo = selectTipo.value;
        const camposMed = document.getElementById("camposMedicamento");
        const camposDiag = document.getElementById("camposDiagnostico");
        const camposEst = document.getElementById("camposEstudio");

        if (camposMed) camposMed.style.display = tipo === "medicamento" ? "block" : "none";
        if (camposDiag) camposDiag.style.display = tipo === "diagnostico" ? "block" : "none";
        if (camposEst) camposEst.style.display = tipo === "estudio" ? "block" : "none";

        ocultarMensaje(document.getElementById("errorAgregarAccion"));
    }

    function validarDosisJS(dosis) {
        const valor = (dosis || "").trim();
        if (!valor) {
            return "La dosis es obligatoria.";
        }
        if (/(^|\s)-\s*\d/.test(valor)) {
            return "La dosis debe tener una cantidad válida mayor que cero.";
        }
        if (!/^[0-9a-zA-ZáéíóúÁÉÍÓÚüÜñÑ\s.,/%°µ()-]+$/.test(valor)) {
            return "La dosis contiene caracteres no válidos. Usa números y unidades de medición (ej. 500 mg).";
        }
        const coincidencia = valor.match(/\d+(?:[.,]\d+)?/);
        if (!coincidencia) {
            return "La dosis debe incluir una cantidad numérica mayor que cero (ej. 500 mg).";
        }
        const numero = parseFloat(coincidencia[0].replace(",", "."));
        if (isNaN(numero) || numero <= 0) {
            return "La dosis debe ser mayor que cero.";
        }
        return null;
    }

    function validarIndicacionActiva(form) {
        const selectTipo = form.querySelector("#selectTipoIndicacion");
        const tipo = selectTipo ? selectTipo.value : "medicamento";

        if (tipo === "medicamento") {
            const selectMed = form.querySelector("#selectMedicamento");
            const inputDosis = form.querySelector("#inputDosis");
            const inputFrec = form.querySelector("#inputFrecuencia");
            const inputCant = form.querySelector("#inputCantidad");

            if (!selectMed || !selectMed.value.trim()) {
                return "Debes seleccionar un medicamento.";
            }
            const errDosis = validarDosisJS(inputDosis ? inputDosis.value : "");
            if (errDosis) {
                return errDosis;
            }
            if (!inputFrec || !inputFrec.value.trim()) {
                return "La frecuencia es obligatoria.";
            }
            const cantVal = inputCant ? inputCant.value.trim() : "";
            if ((inputCant && inputCant.validity && inputCant.validity.badInput) || !/^[1-9]\d*$/.test(cantVal)) {
                return "La cantidad debe ser un número entero positivo mayor a cero.";
            }
            return null;
        }

        if (tipo === "diagnostico") {
            const diag = form.querySelector("#inputDiagnostico");
            if (!diag || !diag.value.trim()) {
                return "El campo de diagnóstico no debe estar vacío.";
            }
            return null;
        }

        if (tipo === "estudio") {
            const est = form.querySelector("#inputEstudio");
            if (!est || !est.value.trim()) {
                return "El campo de estudio no debe estar vacío.";
            }
            return null;
        }

        return "Tipo de indicación no válido.";
    }

    function hayEntradaPendienteConsultorio(form) {
        const selectTipo = form.querySelector("#selectTipoIndicacion");
        const tipo = selectTipo ? selectTipo.value : "medicamento";

        if (tipo === "diagnostico") {
            const diag = form.querySelector("#inputDiagnostico");
            return !!(diag && diag.value.trim());
        }
        if (tipo === "estudio") {
            const est = form.querySelector("#inputEstudio");
            return !!(est && est.value.trim());
        }
        const selectMed = form.querySelector("#selectMedicamento");
        const inputDosis = form.querySelector("#inputDosis");
        const inputFrec = form.querySelector("#inputFrecuencia");
        const inputCant = form.querySelector("#inputCantidad");
        const cantVal = inputCant ? inputCant.value.trim() : "";
        return !!(
            (selectMed && selectMed.value.trim()) ||
            (inputDosis && inputDosis.value.trim()) ||
            (inputFrec && inputFrec.value.trim()) ||
            (inputCant && inputCant.validity && inputCant.validity.badInput) ||
            (cantVal !== "" && cantVal !== "1")
        );
    }

    function limpiarCamposIndicacion(form) {
        const selectMed = form.querySelector("#selectMedicamento");
        const inputDosis = form.querySelector("#inputDosis");
        const inputFrec = form.querySelector("#inputFrecuencia");
        const inputCant = form.querySelector("#inputCantidad");
        const inputDiag = form.querySelector("#inputDiagnostico");
        const inputEst = form.querySelector("#inputEstudio");

        if (selectMed) selectMed.value = "";
        if (inputDosis) inputDosis.value = "";
        if (inputFrec) inputFrec.value = "";
        if (inputCant) inputCant.value = "1";
        if (inputDiag) inputDiag.value = "";
        if (inputEst) inputEst.value = "";
    }

    async function refrescarListaAccionesConsultorio() {
        const doc = await fetchHtmlDoc("index.jsp?vista=consultorio");
        const listaNueva = doc.getElementById("listaAccionesConsultorio");
        const listaActual = document.getElementById("listaAccionesConsultorio");
        if (listaNueva && listaActual) {
            listaActual.innerHTML = listaNueva.innerHTML;
        }
        const btnDeshacerNuevo = doc.getElementById("btnDeshacerAccion");
        const btnDeshacerActual = document.getElementById("btnDeshacerAccion");
        if (btnDeshacerNuevo && btnDeshacerActual) {
            btnDeshacerActual.disabled = btnDeshacerNuevo.disabled;
        }
        const selectMedNuevo = doc.getElementById("selectMedicamento");
        const selectMedActual = document.getElementById("selectMedicamento");
        if (selectMedNuevo && selectMedActual) {
            const valorPrevio = selectMedActual.value;
            selectMedActual.innerHTML = selectMedNuevo.innerHTML;
            if (valorPrevio && selectMedActual.querySelector('option[value="' + CSS.escape(valorPrevio) + '"]')) {
                selectMedActual.value = valorPrevio;
            }
        }
        syncChrome(doc);
    }

    async function manejarSubmitConsultorio(form, submitter) {
        const accion = (submitter && submitter.value) || ultimoAccionConsultorio || "guardar_borrador";
        const errorAgregarEl = document.getElementById("errorAgregarAccion");
        const msgConsultorioEl = document.getElementById("mensajeConsultorio");

        ocultarMensaje(errorAgregarEl);
        ocultarMensaje(msgConsultorioEl);

        if (accion === "agregar_accion") {
            const errInd = validarIndicacionActiva(form);
            if (errInd) {
                mostrarMensaje(errorAgregarEl, false, errInd);
                return;
            }

            await ejecutarConBloqueo(submitter, async function () {
                const datos = new URLSearchParams(new FormData(form));
                datos.set("accion", "agregar_accion");
                try {
                    const { data } = await postFormAjax(form.action, datos);
                    if (!data.exito) {
                        mostrarMensaje(errorAgregarEl, false, data.mensaje);
                        return;
                    }
                    await refrescarListaAccionesConsultorio();
                    limpiarCamposIndicacion(form);
                    ocultarMensaje(errorAgregarEl);
                } catch (e) {
                    mostrarMensaje(errorAgregarEl, false, "No se pudo conectar con el servidor. Intenta más tarde.");
                }
            });
            return;
        }

        if (accion === "deshacer") {
            await ejecutarConBloqueo(submitter, async function () {
                const datos = new URLSearchParams(new FormData(form));
                datos.set("accion", "deshacer");
                try {
                    const { data } = await postFormAjax(form.action, datos);
                    if (!data.exito) {
                        mostrarMensaje(msgConsultorioEl, false, data.mensaje);
                        return;
                    }
                    await refrescarListaAccionesConsultorio();
                } catch (e) {
                    mostrarMensaje(msgConsultorioEl, false, "No se pudo conectar con el servidor. Intenta más tarde.");
                }
            });
            return;
        }

        if (accion === "guardar_borrador") {
            await ejecutarConBloqueo(submitter, async function () {
                const datos = new URLSearchParams(new FormData(form));
                datos.set("accion", "guardar_borrador");
                try {
                    const { data } = await postFormAjax(form.action, datos);
                    mostrarMensaje(msgConsultorioEl, !!data.exito, data.mensaje);
                } catch (e) {
                    mostrarMensaje(msgConsultorioEl, false, "No se pudo conectar con el servidor. Intenta más tarde.");
                }
            });
            return;
        }

        if (accion === "finalizar") {
            const errores = [];
            const sintomas = form.querySelector("#inputSintomas");
            const signos = form.querySelector("#inputSignos");
            const antecedentes = form.querySelector("#inputAntecedentes");

            if (!sintomas || !sintomas.value.trim()) {
                errores.push("La sintomatología es obligatoria.");
            }
            if (!signos || !signos.value.trim()) {
                errores.push("Los signos vitales son obligatorios.");
            }
            if (!antecedentes || !antecedentes.value.trim()) {
                errores.push("Los antecedentes son obligatorios.");
            }

            const listaAcciones = document.getElementById("listaAccionesConsultorio");
            const tieneAccionesPrevias = listaAcciones
                ? listaAcciones.querySelectorAll(".item-receta").length > 0
                : false;

            if (!tieneAccionesPrevias || hayEntradaPendienteConsultorio(form)) {
                const errInd = validarIndicacionActiva(form);
                if (errInd) {
                    errores.push(errInd);
                }
            }

            if (errores.length > 0) {
                mostrarMensaje(msgConsultorioEl, false, errores.join(" "));
                return;
            }

            await ejecutarConBloqueo(submitter, async function () {
                const datos = new URLSearchParams(new FormData(form));
                datos.set("accion", "finalizar");
                try {
                    const { data } = await postFormAjax(form.action, datos);
                    if (!data.exito) {
                        mostrarMensaje(msgConsultorioEl, false, data.mensaje);
                        return;
                    }
                    await cargarVista("index.jsp?vista=consultorio", false);
                    const msgPost = document.getElementById("mensajeConsultorio");
                    mostrarMensaje(msgPost, true, data.mensaje);
                } catch (e) {
                    mostrarMensaje(msgConsultorioEl, false, "No se pudo conectar con el servidor. Intenta más tarde.");
                }
            });
        }
    }

    // ===================== Triage y Otros Módulos =====================

    function validarNombreTriageJS(nombre) {
        const valor = (nombre || "").trim();
        if (!valor) {
            return "El nombre del paciente es obligatorio.";
        }
        if (valor.length > 120) {
            return "El nombre del paciente no debe exceder 120 caracteres.";
        }
        if (!/^[\p{L}]+(?:(?:\s+|-)[\p{L}]+)*$/u.test(valor)) {
            return "El nombre no puede contener números ni símbolos.";
        }
        return null;
    }

    function validarEdadTriageJS(inputEdad) {
        if (!inputEdad) {
            return "La edad del paciente es obligatoria.";
        }
        if (inputEdad.validity && inputEdad.validity.badInput) {
            return "La edad debe ser un número entero válido (sin letras ni decimales).";
        }
        const valor = (inputEdad.value || "").trim();
        if (!valor) {
            return "La edad del paciente es obligatoria.";
        }
        if (!/^-?\d+$/.test(valor)) {
            return "La edad debe ser un número entero válido (sin letras ni decimales).";
        }
        const edad = parseInt(valor, 10);
        if (isNaN(edad) || edad < 1 || edad > 120) {
            return "La edad debe ser un número entero entre 1 y 120 años.";
        }
        return null;
    }

    function validarMotivoTriageJS(motivo) {
        const valor = (motivo || "").trim();
        if (!valor) {
            return "El motivo de consulta del paciente es obligatorio.";
        }
        if (valor.length > 120) {
            return "El motivo de consulta del paciente no debe exceder 120 caracteres.";
        }
        if (!/^[\p{L}]+(?:(?:\s+|-)[\p{L}]+)*$/u.test(valor)) {
            return "El motivo de consulta no puede contener números ni símbolos.";
        }
        return null;
    }

    function validarFormularioTriageJS(form) {
        const inputNombre = form.querySelector("#inputNombreTriage");
        const inputEdad = form.querySelector("#inputEdadTriage");
        const selectGenero = form.querySelector("#selectGeneroTriage");
        const inputMotivo = form.querySelector("#inputMotivoTriage");

        const errNombre = validarNombreTriageJS(inputNombre ? inputNombre.value : "");
        if (errNombre) return errNombre;

        const errEdad = validarEdadTriageJS(inputEdad);
        if (errEdad) return errEdad;

        const errMotivo = validarMotivoTriageJS(inputMotivo ? inputMotivo.value : "");
        if (errMotivo) return errMotivo;

        if (!selectGenero || !selectGenero.value.trim()) {
            return "El género es obligatorio.";
        }
        if (!inputMotivo || !inputMotivo.value.trim()) {
            return "El motivo de consulta es obligatorio.";
        }
        return null;
    }

    async function manejarSubmitTriage(form, submitter) {
        const msgEl = document.getElementById("mensajeTriage");
        ocultarMensaje(msgEl);

        const errValidacion = validarFormularioTriageJS(form);
        if (errValidacion) {
            mostrarMensaje(msgEl, false, errValidacion);
            return;
        }

        await ejecutarConBloqueo(submitter, async function () {
            const datos = new URLSearchParams(new FormData(form));
            try {
                const { data } = await postFormAjax(form.action, datos);
                if (!data.exito) {
                    mostrarMensaje(msgEl, false, data.mensaje);
                    return;
                }
                const urlLimpia = "index.jsp?vista=triage";
                await cargarVista(urlLimpia, false);
                window.history.replaceState({}, "", urlLimpia);
                mostrarMensaje(document.getElementById("mensajeTriage"), true, data.mensaje);
            } catch (e) {
                mostrarMensaje(msgEl, false, "No se pudo conectar con el servidor. Intenta más tarde.");
            }
        });
    }

    async function manejarSubmitLlamarTriage(form, submitter) {
        const msgEl = document.getElementById("mensajeLlamarTriage");
        ocultarMensaje(msgEl);

        await ejecutarConBloqueo(submitter, async function () {
            const datos = new URLSearchParams(new FormData(form));
            try {
                const { data } = await postFormAjax(form.action, datos);
                if (!data.exito) {
                    mostrarMensaje(msgEl, false, data.mensaje);
                    return;
                }
                await cargarVista("index.jsp?vista=triage", false);
                mostrarMensaje(document.getElementById("mensajeLlamarTriage"), true, data.mensaje);
            } catch (e) {
                mostrarMensaje(msgEl, false, "No se pudo conectar con el servidor. Intenta más tarde.");
            }
        });
    }

    async function manejarSubmitEliminarTriage(form, submitter) {
        if (!confirm("¿Eliminar paciente de la cola?")) return;
        await ejecutarConBloqueo(submitter, async function () {
            const datos = new URLSearchParams(new FormData(form));
            try {
                const { data } = await postFormAjax(form.action, datos);
                await cargarVista("index.jsp?vista=triage", false);
                mostrarMensaje(document.getElementById("mensajeLlamarTriage"), !!data.exito, data.mensaje);
            } catch (e) {
                mostrarMensaje(document.getElementById("mensajeLlamarTriage"), false, "No se pudo conectar con el servidor.");
            }
        });
    }

    async function manejarSubmitHistorial(form, submitter) {
        if (!confirm("¿Retirar la consulta del tope para reevaluarla?")) return;
        const msgEl = document.getElementById("mensajeHistorial");
        await ejecutarConBloqueo(submitter, async function () {
            const datos = new URLSearchParams(new FormData(form));
            try {
                const { data } = await postFormAjax(form.action, datos);
                if (!data.exito) {
                    mostrarMensaje(msgEl, false, data.mensaje);
                    return;
                }
                await cargarVista("index.jsp?vista=historial", false);
                mostrarMensaje(document.getElementById("mensajeHistorial"), true, data.mensaje);
            } catch (e) {
                mostrarMensaje(msgEl, false, "No se pudo conectar con el servidor. Intenta más tarde.");
            }
        });
    }

    async function manejarSubmitFarmacia(form, submitter) {
        const msgEl = document.getElementById("mensajeFarmacia");
        await ejecutarConBloqueo(submitter, async function () {
            const datos = new URLSearchParams(new FormData(form));
            try {
                const { data } = await postFormAjax(form.action, datos);
                if (!data.exito) {
                    mostrarMensaje(msgEl, false, data.mensaje);
                    return;
                }
                await cargarVista("index.jsp?vista=farmacia", false);
                mostrarMensaje(document.getElementById("mensajeFarmacia"), true, data.mensaje);
            } catch (e) {
                mostrarMensaje(msgEl, false, "No se pudo conectar con el servidor. Intenta más tarde.");
            }
        });
    }

    async function actualizarTablaAdmin() {
        const urlActual = window.location.pathname + window.location.search;
        const doc = await fetchHtmlDoc(urlActual);
        const resumenNuevo = doc.getElementById("resumenMedicamentos");
        const tablaNueva = doc.getElementById("tablaMedicamentos");
        if (resumenNuevo && document.getElementById("resumenMedicamentos")) {
            document.getElementById("resumenMedicamentos").innerHTML = resumenNuevo.innerHTML;
        }
        if (tablaNueva && document.getElementById("tablaMedicamentos")) {
            document.getElementById("tablaMedicamentos").innerHTML = tablaNueva.innerHTML;
        }
        syncChrome(doc);
    }

    async function buscarCatalogoAdmin(url) {
        const doc = await fetchHtmlDoc(url);
        const resultadosNuevos = doc.getElementById("resultadosCatalogo");
        const resultadosActuales = document.getElementById("resultadosCatalogo");
        if (resultadosNuevos && resultadosActuales) {
            resultadosActuales.innerHTML = resultadosNuevos.innerHTML;
        }

        const resumenNuevo = doc.querySelector("#tablaMedicamentos .dato-box[style*='margin-top:10px']");
        const resumenActual = document.querySelector("#tablaMedicamentos .dato-box[style*='margin-top:10px']");
        if (resumenActual) {
            if (resumenNuevo) {
                resumenActual.innerHTML = resumenNuevo.innerHTML;
            } else {
                resumenActual.remove();
            }
        } else if (resumenNuevo && resultadosActuales) {
            resultadosActuales.insertAdjacentHTML("beforebegin", resumenNuevo.outerHTML);
        }

        const limpiarActual = document.getElementById("limpiarBusqueda");
        const limpiarNuevo = doc.getElementById("limpiarBusqueda");
        if (limpiarActual && limpiarNuevo) {
            limpiarActual.style.display = limpiarNuevo.style.display;
        }
    }

    async function manejarSubmitMedicamento(form, submitter) {
        const mensaje = document.getElementById("mensajeMedicamento");
        await ejecutarConBloqueo(submitter, async function () {
            const datos = new URLSearchParams(new FormData(form));
            try {
                const { data } = await postFormAjax(form.action, datos);
                mostrarMensaje(mensaje, !!data.exito, data.mensaje);

                if (data.exito) {
                    await actualizarTablaAdmin();
                    form.querySelector('[name="nombre"]').value = "";
                    form.querySelector('[name="cantidad"]').value = "0";
                    form.querySelector('[name="categoria"]').value = "";
                    form.querySelector('[name="caducidad"]').value = "";
                    form.querySelector('[name="accion"]').value = "crear";

                    const idInput = form.querySelector('[name="id"]');
                    if (idInput) idInput.remove();

                    const titulo = document.getElementById("tituloFormulario");
                    if (titulo) titulo.textContent = "Nuevo medicamento";

                    const btnGuardar = document.getElementById("botonGuardar");
                    if (btnGuardar) btnGuardar.textContent = "Guardar medicamento";

                    const cancelar = document.getElementById("cancelarEdicion");
                    if (cancelar) cancelar.remove();

                    const url = new URL(window.location.href);
                    url.searchParams.delete("edit");
                    window.history.replaceState({}, "", url);
                }
            } catch (e) {
                mostrarMensaje(mensaje, false, "No se pudo conectar con el servidor. Intenta más tarde.");
            }
        });
    }

    async function manejarSubmitEliminarMedicamento(form, submitter) {
        if (!confirm("¿Eliminar medicamento?")) return;
        const mensaje = document.getElementById("mensajeMedicamento");
        await ejecutarConBloqueo(submitter, async function () {
            const datos = new URLSearchParams(new FormData(form));
            try {
                const { data } = await postFormAjax(form.action, datos);
                if (data.exito) {
                    await actualizarTablaAdmin();
                }
                mostrarMensaje(mensaje, !!data.exito, data.mensaje);
            } catch (e) {
                mostrarMensaje(mensaje, false, "No se pudo conectar con el servidor. Intenta más tarde.");
            }
        });
    }

    // ===================== Inicialización y Delegación Global =====================

    function inicializarVista() {
        actualizarCamposIndicacion();
    }

    document.addEventListener("click", async function (event) {
        const btnConsultorio = event.target.closest('#formConsultorio button[name="accion"]');
        if (btnConsultorio) {
            ultimoAccionConsultorio = btnConsultorio.value;
            return;
        }

        const limpiar = event.target.closest("#limpiarBusqueda");
        if (limpiar) {
            event.preventDefault();
            try {
                await buscarCatalogoAdmin(limpiar.href);
                const formBuscar = document.getElementById("formBuscarCatalogo");
                if (formBuscar) {
                    formBuscar.querySelector('[name="buscar"]').value = "";
                }
                limpiar.style.display = "none";
                window.history.pushState({}, "", limpiar.href);
            } catch (e) {
                mostrarMensaje(document.getElementById("mensajeMedicamento"), false, "No se pudo limpiar la búsqueda.");
            }
            return;
        }

        const enlace = event.target.closest('a[href*="index.jsp"]');
        if (enlace && !event.ctrlKey && !event.metaKey && !event.shiftKey && !event.altKey) {
            event.preventDefault();
            try {
                await cargarVista(enlace.getAttribute("href"), true);
            } catch (e) {
                window.location.href = enlace.getAttribute("href");
            }
        }
    });

    document.addEventListener("keydown", function (event) {
        const inputEntero = event.target.closest("#inputCantidad, #inputEdadTriage");
        if (!inputEntero) return;

        if (event.ctrlKey || event.metaKey || event.altKey) return;
        const permitidas = [
            "Backspace", "Delete", "Tab", "Enter", "Escape",
            "ArrowLeft", "ArrowRight", "ArrowUp", "ArrowDown", "Home", "End"
        ];
        if (permitidas.indexOf(event.key) !== -1) return;
        if (!/^\d$/.test(event.key)) {
            event.preventDefault();
        }
    });

    document.addEventListener("paste", function (event) {
        const inputEntero = event.target.closest("#inputCantidad, #inputEdadTriage");
        if (!inputEntero || !event.clipboardData) return;

        const textoPegado = event.clipboardData.getData("text") || "";
        if (!/^\d+$/.test(textoPegado.trim())) {
            event.preventDefault();
        }
    });

    document.addEventListener("input", function (event) {
        const inputEntero = event.target.closest("#inputCantidad, #inputEdadTriage");
        if (!inputEntero) return;

        const limpio = inputEntero.value.replace(/\D+/g, "");
        if (inputEntero.value !== limpio) {
            inputEntero.value = limpio;
        }
    });

    document.addEventListener("change", async function (event) {
        if (event.target.matches("#selectTipoIndicacion")) {
            actualizarCamposIndicacion();
            return;
        }

        if (event.target.matches("#selectOrdenFarmacia")) {
            const url = "index.jsp?vista=farmacia&inv=1&orden=" + encodeURIComponent(event.target.value);
            try {
                await cargarVista(url, true);
            } catch (e) {
                mostrarMensaje(document.getElementById("mensajeFarmacia"), false, "No se pudo ordenar el inventario.");
            }
            return;
        }

        const formOrdenAdmin = event.target.closest("#formOrden");
        if (formOrdenAdmin) {
            const datos = new URLSearchParams(new FormData(formOrdenAdmin));
            const formBuscar = document.getElementById("formBuscarCatalogo");
            if (formBuscar) {
                const textoBuscar = formBuscar.querySelector('[name="buscar"]').value;
                if (textoBuscar.trim() !== "") {
                    datos.set("buscar", textoBuscar);
                }
            }
            const url = formOrdenAdmin.action + "?" + datos.toString();
            try {
                await buscarCatalogoAdmin(url);
                window.history.pushState({}, "", url);
            } catch (e) {
                mostrarMensaje(document.getElementById("mensajeMedicamento"), false, "No se pudo cambiar el orden.");
            }
        }
    });

    document.addEventListener("submit", async function (event) {
        const form = event.target;

        if (form.matches("#formConsultorio")) {
            event.preventDefault();
            await manejarSubmitConsultorio(form, event.submitter);
            return;
        }

        if (form.matches("#formTriage")) {
            event.preventDefault();
            await manejarSubmitTriage(form, event.submitter);
            return;
        }

        if (form.matches(".formEliminarTriage")) {
            event.preventDefault();
            await manejarSubmitEliminarTriage(form, event.submitter);
            return;
        }

        if (form.matches("#formLlamarSiguiente")) {
            event.preventDefault();
            await manejarSubmitLlamarTriage(form, event.submitter);
            return;
        }

        if (form.matches("#formRetirarHistorial")) {
            event.preventDefault();
            await manejarSubmitHistorial(form, event.submitter);
            return;
        }

        if (form.matches("#formDespacharReceta")) {
            event.preventDefault();
            await manejarSubmitFarmacia(form, event.submitter);
            return;
        }

        if (form.matches("#formMedicamento")) {
            event.preventDefault();
            await manejarSubmitMedicamento(form, event.submitter);
            return;
        }

        if (form.matches(".formEliminarMedicamento")) {
            event.preventDefault();
            await manejarSubmitEliminarMedicamento(form, event.submitter);
            return;
        }

        if (form.matches("#formBuscarCatalogo")) {
            event.preventDefault();
            const datos = new URLSearchParams(new FormData(form));
            const formOrden = document.getElementById("formOrden");
            if (formOrden) {
                const ordenVal = formOrden.querySelector('[name="orden"]').value;
                const dirVal = formOrden.querySelector('[name="dir"]').value;
                if (ordenVal) datos.set("orden", ordenVal);
                if (dirVal) datos.set("dir", dirVal);
            }
            const url = form.action + "?" + datos.toString();
            try {
                await buscarCatalogoAdmin(url);
                window.history.pushState({}, "", url);
            } catch (e) {
                mostrarMensaje(document.getElementById("mensajeMedicamento"), false, "No se pudo realizar la búsqueda.");
            }
        }
    });

    window.addEventListener("popstate", function () {
        cargarVista(window.location.href, false).catch(function () {});
    });

    document.addEventListener("DOMContentLoaded", function () {
        inicializarVista();
    });
})();
