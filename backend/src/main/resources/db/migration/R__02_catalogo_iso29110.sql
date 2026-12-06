-- Catálogo inicial ISO/IEC 29110 (Tabla 6 de la guía de la actividad).
-- Fuentes, títulos oficiales, vigencia y verificación de acceso: CAT-01.
-- No contiene documentos protegidos: solo metadatos, paráfrasis propia y enlaces oficiales.
-- Migración repetible: se reaplica cuando cambia su checksum.
INSERT INTO norma (
    familia_id, codigo, titulo, edicion, tipo, audiencia, proposito,
    introduccion, enlace_oficial, tipo_acceso, activo
)
VALUES
    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-1-1', 'Visión general', '2024', 'VISION_GENERAL',
     'Todas las personas interesadas en la familia ISO/IEC 29110: VSE, clientes, evaluadores y productores de normas.',
     'Presenta los conceptos, las características de una VSE y la taxonomía de perfiles de la serie.',
     'La parte 1-1:2024 sustituye el informe técnico de visión general de 2016 y actualiza la estructura de la familia. Explica qué es una VSE, cómo se organizan los perfiles de ciclo de vida y cómo se relacionan los documentos de la serie. Es el punto de entrada recomendado antes de consultar las especificaciones y guías.',
     'https://www.iso.org/standard/85337.html', 'GRATUITO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-1-2', 'Vocabulario', '2024', 'VISION_GENERAL',
     'VSE, clientes, evaluadores y productores de normas que necesitan un lenguaje común.',
     'Define los términos comunes utilizados en la familia ISO/IEC 29110.',
     'La parte 1-2:2024 reúne el vocabulario compartido por la serie y sustituye la versión anterior del informe técnico de visión general en lo relativo a terminología. Ayuda a interpretar de forma consistente perfiles, procesos, actividades, tareas y productos de trabajo.',
     'https://www.iso.org/standard/85338.html', 'GRATUITO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-2-1', 'Marco y taxonomía de perfiles', '2015', 'PERFIL',
     'Productores de normas y responsables de definir perfiles de ciclo de vida.',
     'Establece las reglas para definir y estructurar perfiles de la familia.',
     'La parte 2-1:2015 describe el marco y la taxonomía que permiten construir perfiles a partir de procesos, actividades y tareas. Sirve de referencia para comprender cómo se derivan los perfiles de Entrada, Básico, Intermedio y Avanzado y sus documentos de guía.',
     'https://www.iso.org/standard/62712.html', 'PAGO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-3-1', 'Guía de evaluación', '2020', 'EVALUACION_CERTIFICACION',
     'Evaluadores de proceso y organizaciones VSE que preparan una evaluación.',
     'Explica cómo evaluar los procesos de una VSE frente a un perfil.',
     'La parte 3-1:2020, publicada como informe técnico, orienta la planificación y ejecución de evaluaciones de proceso: selección del perfil, recolección de evidencias, entrevistas y registro de hallazgos. Es la referencia metodológica para interpretar los resultados de las listas de verificación.',
     'https://www.iso.org/standard/71951.html', 'PAGO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-3-2', 'Esquema de certificación de conformidad', '2018 + Amd 1:2025', 'EVALUACION_CERTIFICACION',
     'Organismos de certificación, evaluadores y VSE interesadas en certificar conformidad.',
     'Define los requisitos para certificar la conformidad de procesos con un perfil.',
     'La parte 3-2:2018 establece el esquema de certificación de conformidad de procesos de la familia. La enmienda 1:2025 elimina la recertificación obligatoria cada tres años; el sistema registra esta edición compuesta y enlaza la ficha oficial sin reproducir el documento.',
     'https://www.iso.org/standard/62732.html', 'PAGO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-4-1', 'Especificaciones de perfiles de software', '2018', 'PERFIL',
     'VSE y evaluadores que necesitan conocer los requisitos normativos de los perfiles de software.',
     'Contiene los requisitos normativos, el qué hacer, de los perfiles genéricos de software.',
     'La parte 4-1:2018 define las especificaciones de los perfiles de software del grupo genérico. Sus procesos, actividades y tareas sirven de base para las guías de gestión e ingeniería y para construir las listas de verificación del sistema.',
     'https://www.iso.org/standard/67223.html', 'PAGO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-5-1-1', 'Guía del Perfil de Entrada', '2012', 'GUIA',
     'Emprendimientos y proyectos pequeños que inician la mejora de procesos.',
     'Explica cómo aplicar el perfil de Entrada en proyectos de menor tamaño o madurez.',
     'La parte 5-1-1:2012, publicada como informe técnico, ofrece orientación de gestión e ingeniería para el perfil de Entrada. El catálogo ISO la marca como retirada y lista una edición 2025; el proyecto conserva la edición de la Tabla 6 y documenta la diferencia en CAT-01.',
     'https://www.iso.org/standard/60389.html', 'VERIFICAR', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-5-1-2', 'Guía del Perfil Básico', '2011', 'GUIA',
     'VSE que desarrollan software y gestionan un proyecto a la vez.',
     'Orienta la aplicación de los procesos de gestión de proyectos e implementación de software del Perfil Básico.',
     'La parte 5-1-2:2011, publicada como informe técnico, es la guía central para las listas de verificación de este proyecto. El catálogo ISO la marca como retirada y lista una edición 2025; se mantiene la edición indicada por la guía de la actividad y se registra la diferencia en CAT-01.',
     'https://www.iso.org/standard/51153.html', 'VERIFICAR', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-5-1-3', 'Guía del Perfil Intermedio', '2017', 'GUIA',
     'VSE que gestionan varios proyectos de forma simultánea.',
     'Explica cómo aplicar el Perfil Intermedio en una organización con múltiples proyectos.',
     'La parte 5-1-3:2017, publicada como informe técnico, amplía las prácticas del Perfil Básico para coordinar varios proyectos y compartir recursos. El catálogo ISO indica que será revisada; la edición de referencia es la exigida por la Tabla 6 de la guía de la actividad.',
     'https://www.iso.org/standard/69603.html', 'PAGO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-5-1-4', 'Guía del Perfil Avanzado', '2018', 'GUIA',
     'VSE que buscan crecer y sostener el negocio de software.',
     'Orienta la aplicación del Perfil Avanzado en crecimiento y sostenibilidad.',
     'La parte 5-1-4:2018, publicada como informe técnico, aborda prácticas para escalar la organización, gestionar el portafolio y sostener la mejora continua. El catálogo ISO indica que será revisada; se mantiene la edición de la Tabla 6 de la guía de la actividad.',
     'https://www.iso.org/standard/72898.html', 'PAGO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-5-3', 'Guía de prestación de servicios', '2018', 'GUIA',
     'VSE que prestan servicios de tecnologías de información.',
     'Define procesos y orientación para la gestión y prestación de servicios de TI.',
     'La parte 5-3:2018, publicada como informe técnico, adapta la familia al trabajo de prestación de servicios en lugar del desarrollo de productos. Es la referencia para organizaciones cuya actividad principal es operar o mantener servicios.',
     'https://www.iso.org/standard/69049.html', 'PAGO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-5-4', 'Guía de desarrollo ágil', '2025', 'GUIA',
     'VSE y equipos que combinan prácticas ágiles con los perfiles de la familia.',
     'Integra eventos y prácticas ágiles con el Perfil Básico de software.',
     'La parte 5-4:2025 muestra cómo mapear prácticas ágiles con los procesos del Perfil Básico, conservando la trazabilidad de productos de trabajo y evidencias. Es una incorporación reciente a la serie y se ofrece sin costo en el catálogo ISO.',
     'https://www.iso.org/standard/82668.html', 'GRATUITO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-5-6-1', 'Guía de ingeniería de sistemas — Entrada', '2015', 'GUIA',
     'VSE que desarrollan productos que combinan hardware y software.',
     'Orienta la aplicación del perfil de Entrada en ingeniería de sistemas.',
     'La parte 5-6-1:2015, publicada como informe técnico, adapta la familia a proyectos de sistemas con componentes de hardware y software. El catálogo ISO la ofrece sin costo; el sistema solo enlaza la ficha oficial.',
     'https://www.iso.org/standard/66342.html', 'GRATUITO', TRUE),

    ((SELECT id FROM familia WHERE nombre = 'ISO/IEC 29110'),
     '29110-5-6-2', 'Guía de ingeniería de sistemas — Básico', '2014', 'GUIA',
     'VSE que gestionan proyectos de ingeniería de sistemas con hardware y software.',
     'Orienta la aplicación del Perfil Básico en ingeniería de sistemas.',
     'La parte 5-6-2:2014, publicada como informe técnico, ofrece la guía de gestión e ingeniería para el Perfil Básico en proyectos de sistemas. El catálogo ISO la ofrece sin costo; se mantiene la edición indicada por la Tabla 6 de la guía de la actividad.',
     'https://www.iso.org/standard/63371.html', 'GRATUITO', TRUE)
ON CONFLICT (codigo) DO UPDATE SET
    familia_id = EXCLUDED.familia_id,
    titulo = EXCLUDED.titulo,
    edicion = EXCLUDED.edicion,
    tipo = EXCLUDED.tipo,
    audiencia = EXCLUDED.audiencia,
    proposito = EXCLUDED.proposito,
    introduccion = EXCLUDED.introduccion,
    enlace_oficial = EXCLUDED.enlace_oficial,
    tipo_acceso = EXCLUDED.tipo_acceso,
    activo = EXCLUDED.activo;