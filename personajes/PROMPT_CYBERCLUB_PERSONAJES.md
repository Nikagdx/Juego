CYBERCLUB — PROMPT MAESTRO DE PERSONAJES Y LOBBY
=================================================

TRABAJA SOBRE EL REPOSITORIO EXISTENTE Nikagdx/Juego, rama cyberclub-personajes.
Antes de editar, inspecciona la arquitectura, motor, renderizador, assets y compilación. Conserva los sistemas que ya funcionan. No inventes clases, rutas, APIs ni recursos.

OBJETIVO VISUAL DEL LOBBY
Usa la referencia visual del lobby CYBERCLUB compartida por el usuario:
- Fondo 3D anime/cyberpunk azul y violeta.
- Personaje 3D completo en el centro, sobre plataforma.
- Perfil y nivel arriba a la izquierda.
- Monedas y gemas arriba.
- Accesos a amigos, mensajes y ajustes.
- Menú lateral: Personajes, Armas, Inventario, Amigos, Perfil, Estadísticas, Tienda y Eventos.
- Panel de retratos de personajes a la derecha con categorías.
- Acciones: Vestuario, Habilidad e Inspeccionar.
- Selector de modo/mapa y botón JUGAR.
La interfaz debe ser funcional y responsive en Android; cada botón debe navegar o ejecutar una acción real, no ser decorativo.

20 PERSONAJES ANIME ORIGINALES
Crear 20 personajes distintos. Cada uno debe tener cara, ojos, expresiones, peinado, silueta, ropa, accesorios, zapatos, paleta de color e identidad visual propios. Añadir nombre, rareza, descripción, habilidad y animaciones compatibles con los sistemas actuales. No crear 20 recolores de un único modelo.

MIKU Y RYO — DISEÑO FIJO
- Miku: conservar la identidad visual de la referencia enviada: cabello turquesa largo en dos coletas y la vestimenta de su imagen. Tenis negros, blancos y turquesa, personalizados.
- Ryo: conservar la referencia enviada: cabello azul corto, rostro original, camisa clara con lazo, chaqueta oscura amplia y falda azul marino. Tenis deportivos blancos, grises y azules, con detalle lateral abstracto discreto, sin logotipo ni nombre de marca.
- No intercambiar ropa ni calzado.
- Los otros 18 personajes pueden tener diseños originales variados, con estilo anime coherente.

MODELOS Y ASSETS 3D
Se necesitan modelos GLB/GLTF auténticos, no ilustraciones renombradas:
- Malla 3D completa, materiales y texturas.
- Rig/esqueleto y pesos de skinning si el motor lo soporta.
- Animaciones o archivos de animación separados compatibles.
- Escala, orientación y origen correctos.
- Verificación de carga dentro del motor.
Si no puedes crear un GLB real, dilo claramente y deja el asset como pendiente. No generes archivos vacíos ni uses imágenes 2D como modelos 3D.

INSPECCIÓN
- Personajes: rotación 360°, zoom y vista de ropa/accesorios.
- Armas: rotación 360°, zoom y vista de skins.
- Amigos: abrir perfil, ver personaje equipado y estadísticas públicas.

AMIGOS Y DESCUBRIR JUGADORES
Separar:
1. Amigos aceptados: lista, estado si está disponible, perfil público, invitación a sala y eliminar.
2. Añadir jugadores: descubrir cuentas que hayan jugado CYBERCLUB y que permitan aparecer en búsquedas; búsqueda por nombre o ID público; botón Añadir; solicitudes pendientes; aceptar, rechazar y cancelar.
Usar backend real y paginación. No mostrar correos, contraseñas, tokens ni ubicación precisa. Incluir privacidad de descubrimiento, controles de solicitudes, bloqueo y denuncia. Si no existe backend, documentar e implementar la capa de servicio necesaria; no simular una lista real con datos falsos.

ARMAS
Mejorar modelos 3D, texturas, animación de equipamiento/recarga, inspección, efectos y sonidos originales o con licencia compatible, conservando la lógica de combate existente.

ORDEN
1. Auditar proyecto y motor.
2. Implementar lobby y navegación.
3. Preparar pipeline GLB/GLTF y probar un personaje.
4. Integrar y probar Miku y Ryo.
5. Añadir los otros 18 por etapas.
6. Inspección de personajes y armas.
7. Amigos y descubrimiento con backend.
8. Optimización y compilación Android.

CALIDAD Y ENTREGA
No borrar sistemas funcionales. Verificar rutas, dependencias, recursos y referencias. Probar renderizado, selección, equipamiento, animaciones, inspección y pantallas sociales. Entregar código, assets reales, licencias, estructura de carpetas, changelog y pasos de compilación. No declarar terminada una función que no esté implementada y probada.

IMPORTANTE: las imágenes de referencia son guías visuales, no modelos 3D jugables.