# GangasFun

Aplicación Android para encontrar oportunidades de segunda mano y calcular márgenes de reventa.

## Estado: MVP funcional (0.1.0)

- Búsqueda por palabra clave en Wallapop, eBay España y Google Shopping.
- Búsqueda ampliada de gangas en la web con términos como ganga, barato, chollo y lote.
- Filtros de categoría, zona y precio máximo.
- Categorías de videojuegos retro, consolas originales, Smash/amiibo, mandos, lotes y otros.
- Búsquedas guardadas localmente en el dispositivo.
- Calculadora de beneficio con gastos y comisión.
- Proyecto Android nativo en Kotlin y Jetpack Compose.

## Importante sobre las fuentes

Esta versión abre búsquedas en las plataformas y muestra sus resultados directamente. No realiza scraping ni inventa anuncios. La búsqueda automática real de nuevos anuncios requiere APIs oficiales, acuerdos o integraciones permitidas por cada plataforma; se incorporarán adaptadores cuando haya una fuente autorizada.

## Compilar

Abre el proyecto con Android Studio (JDK 17) o ejecuta:

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Próximos pasos

1. Añadir adaptadores para fuentes con API autorizada.
2. Historial de precios y detección de anuncios duplicados.
3. Notificaciones cuando las fuentes integradas detecten nuevas coincidencias.
4. Exportación y copia de seguridad de búsquedas.
