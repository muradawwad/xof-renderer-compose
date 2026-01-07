# xof-renderer-compose Module Documentation

## Overview

The `xof-renderer-compose` module provides Compose Multiplatform rendering for XoF feature specifications. It converts `NodeSpec` trees into Compose UI components using a registry-based system.

## Purpose

This module:
- Renders NodeSpec trees to Compose UI
- Provides default renderers for common components
- Supports custom component registration
- Handles binding resolution for dynamic content
- Manages action dispatching and analytics

## Key Components

### RenderNode

**Location**: `src/commonMain/kotlin/com/xof/renderer/compose/RenderNode.kt`

Main composable function that renders a NodeSpec.

```kotlin
@Composable
fun RenderNode(node: NodeSpec, ctx: RenderContext) {
    val renderer = ComponentRegistry.resolve(node.type)
    if (renderer != null) {
        renderer(node, ctx)
    } else {
        DefaultRenderers.Unknown(node, ctx)
    }
}
```

**Process**:
1. Looks up renderer for node type in ComponentRegistry
2. If found, calls renderer with node and context
3. If not found, renders "Unknown component" message

### RenderContext

**Location**: `src/commonMain/kotlin/com/xof/renderer/compose/RenderContext.kt`

Context object passed to renderers containing binding data and callbacks.

```kotlin
data class RenderContext(
    val binding: BindingContext,                    // Binding context for data resolution
    val onAction: (ActionSpec, BindingContext) -> Unit,  // Action handler
    val onImpression: (NodeSpec) -> Unit = {}      // Analytics impression handler
)
```

**Fields**:
- `binding`: Contains state, params, data, and item for binding resolution
- `onAction`: Callback to dispatch actions (navigate, setState, etc.)
- `onImpression`: Callback for analytics impressions

### ComponentRegistry

**Location**: `src/commonMain/kotlin/com/xof/renderer/compose/ComponentRegistry.kt`

Registry for component renderers.

```kotlin
object ComponentRegistry {
    fun register(type: String, renderer: NodeRenderer)
    fun resolve(type: String): NodeRenderer?
    fun registerDefaults()
}
```

#### Methods

##### `fun register(type: String, renderer: NodeRenderer)`

Registers a renderer for a component type.

**Parameters**:
- `type`: Component type name (e.g., "Text", "Button")
- `renderer`: Composable function that renders the component

**Example**:
```kotlin
ComponentRegistry.register("CustomButton") { node, ctx ->
    Button(onClick = { /* ... */ }) {
        Text("Custom")
    }
}
```

##### `fun resolve(type: String): NodeRenderer?`

Resolves a renderer for a component type.

**Returns**: Renderer function, or null if not found

##### `fun registerDefaults()`

Registers all default renderers (Column, Row, Text, Button, etc.).

**Process**:
1. Registers common components
2. Calls `registerPlatformDefaults()` for platform-specific components

### DefaultRenderers

**Location**: `src/commonMain/kotlin/com/xof/renderer/compose/DefaultRenderers.kt`

Object containing default renderers for common components.

#### Column

Vertical layout container.

```kotlin
@Composable
fun Column(node: NodeSpec, ctx: RenderContext) {
    ctx.onImpression(node)
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        node.children.forEach { RenderNode(it, ctx) }
    }
}
```

**Props**: None

**Children**: Renders all children vertically

#### Row

Horizontal layout container.

```kotlin
@Composable
fun Row(node: NodeSpec, ctx: RenderContext) {
    ctx.onImpression(node)
    Row(modifier = Modifier.fillMaxWidth()) {
        node.children.forEach { RenderNode(it, ctx) }
    }
}
```

**Props**: None

**Children**: Renders all children horizontally

#### Text

Text display component.

```kotlin
@Composable
fun Text(node: NodeSpec, ctx: RenderContext) {
    ctx.onImpression(node)
    val text = node.props["text"]?.let { BindingResolver.resolveJson(it, ctx.binding) }
    val str = (text as? JsonPrimitive)?.content ?: text?.toString() ?: ""
    val style = when ((node.props["style"] as? JsonPrimitive)?.contentOrNull) {
        "title" -> MaterialTheme.typography.titleLarge
        "subtitle" -> MaterialTheme.typography.titleMedium
        else -> MaterialTheme.typography.bodyLarge
    }
    Text(str, style = style, modifier = Modifier.padding(vertical = 6.dp))
}
```

**Props**:
- `text`: Text content (supports bindings like `${data.title}`)
- `style`: Text style - "title", "subtitle", or default

**Example**:
```json
{
  "type": "Text",
  "props": {
    "text": "${data.meals[0].strMeal}",
    "style": "title"
  }
}
```

#### Button

Button component with action support.

```kotlin
@Composable
fun Button(node: NodeSpec, ctx: RenderContext) {
    ctx.onImpression(node)
    val labelEl = node.props["text"]?.let { BindingResolver.resolveJson(it, ctx.binding) }
    val label = (labelEl as? JsonPrimitive)?.content ?: "Button"
    val onTap = node.actions["onTap"]
    androidx.compose.material3.Button(
        onClick = {
            ctx.onImpression(node)
            onTap?.let { ctx.onAction(it, ctx.binding) }
        },
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) { Text(label) }
}
```

**Props**:
- `text`: Button label (supports bindings)

**Actions**:
- `onTap`: Action to execute on click

**Example**:
```json
{
  "type": "Button",
  "props": { "text": "Search" },
  "actions": {
    "onTap": { "type": "refresh", "params": { "dataSourceId": "search" } }
  }
}
```

#### TextField

Text input component with state binding.

```kotlin
@Composable
fun TextField(node: NodeSpec, ctx: RenderContext) {
    ctx.onImpression(node)
    val key = (node.props["stateKey"] as? JsonPrimitive)?.contentOrNull ?: return
    val placeholder = (node.props["placeholder"] as? JsonPrimitive)?.contentOrNull ?: ""
    
    var value by remember(ctx.binding.state, key) {
        val v = (ctx.binding.state[key] as? JsonPrimitive)?.contentOrNull ?: ""
        mutableStateOf(v)
    }
    
    OutlinedTextField(
        value = value,
        onValueChange = { new ->
            value = new
            val set = ActionSpec(
                type = "setState",
                params = mapOf("key" to JsonPrimitive(key), "value" to JsonPrimitive(new))
            )
            ctx.onAction(set, ctx.binding)
        },
        placeholder = { Text(placeholder) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    )
}
```

**Props**:
- `stateKey`: Required - Key to store value in engine state
- `placeholder`: Optional placeholder text

**State Management**:
- Reads initial value from `ctx.binding.state[stateKey]`
- Updates state via `setState` action on change

**Example**:
```json
{
  "type": "TextField",
  "props": {
    "stateKey": "search",
    "placeholder": "Enter search term..."
  }
}
```

#### Card

Card container with optional tap action.

```kotlin
@Composable
fun Card(node: NodeSpec, ctx: RenderContext) {
    ctx.onImpression(node)
    val onTap = node.actions["onTap"]
    Surface(
        tonalElevation = 2.dp,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .clickable(enabled = onTap != null) { 
                onTap?.let { ctx.onAction(it, ctx.binding) } 
            }
    ) {
        Column(Modifier.padding(12.dp)) {
            node.children.forEach { RenderNode(it, ctx) }
        }
    }
}
```

**Props**: None

**Children**: Renders all children inside card

**Actions**:
- `onTap`: Action to execute on card click

#### LazyColumn

Lazy list component for displaying arrays.

```kotlin
@Composable
fun LazyColumn(node: NodeSpec, ctx: RenderContext) {
    ctx.onImpression(node)
    val itemsExpr = (node.props["items"] as? JsonPrimitive)?.contentOrNull
    val resolved = if (itemsExpr != null) 
        BindingResolver.resolveStringOrJson(itemsExpr, ctx.binding) 
    else JsonNull
    val arr = resolved as? JsonArray ?: JsonArray(emptyList())
    val template = node.itemTemplate
    
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        itemsIndexed(arr) { _, item ->
            if (template != null) {
                val subCtx = ctx.copy(binding = ctx.binding.copy(item = item))
                RenderNode(template, subCtx)
            } else {
                Text(item.toString(), modifier = Modifier.padding(12.dp))
            }
        }
    }
}
```

**Props**:
- `items`: Required - Binding expression to array (e.g., `${data.meals}`)

**Item Template**:
- `itemTemplate`: NodeSpec to render for each item
- Item is available in binding context as `item`

**Example**:
```json
{
  "type": "LazyColumn",
  "props": {
    "items": "${data.meals}"
  },
  "itemTemplate": {
    "type": "Card",
    "children": [
      {
        "type": "Text",
        "props": { "text": "${item.strMeal}" }
      }
    ]
  }
}
```

#### Spacer

Vertical spacing component.

```kotlin
@Composable
fun Spacer(node: NodeSpec, ctx: RenderContext) {
    val h = (node.props["heightDp"] as? JsonPrimitive)?.intOrNull ?: 8
    Spacer(modifier = Modifier.height(h.dp))
}
```

**Props**:
- `heightDp`: Height in density-independent pixels (default: 8)

#### Divider

Horizontal divider line.

```kotlin
@Composable
fun Divider(node: NodeSpec, ctx: RenderContext) {
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
}
```

**Props**: None

#### Unknown

Fallback renderer for unknown component types.

```kotlin
@Composable
fun Unknown(node: NodeSpec, ctx: RenderContext) {
    Text("Unknown component type: ${node.type}", modifier = Modifier.padding(12.dp))
}
```

## Platform-Specific Components

### registerPlatformDefaults()

**Location**: Platform-specific files

Expect function for platform-specific component registration.

**Android**: `src/androidMain/kotlin/com/xof/renderer/compose/ComponentRegistry.android.kt`

Registers Image component using Coil:

```kotlin
actual fun registerPlatformDefaults() {
    ComponentRegistry.register("Image") { node, ctx ->
        val srcEl = node.props["url"] ?: node.props["src"] ?: JsonNull
        val resolved = BindingResolver.resolveJson(srcEl, ctx.binding)
        val url = (resolved as? JsonPrimitive)?.contentOrNull
        if (url.isNullOrBlank()) return@register
        
        val height = (node.props["heightDp"] as? JsonPrimitive)?.intOrNull ?: 120
        val contentDescription = (node.props["contentDescription"] as? JsonPrimitive)?.contentOrNull
        
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(url)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription ?: "image",
            modifier = Modifier
                .fillMaxWidth()
                .height(height.dp)
                .padding(vertical = 6.dp)
        )
    }
}
```

**iOS**: `src/iosMain/kotlin/com/xof/renderer/compose/ComponentRegistry.ios.kt`

Currently no-op (can be extended for iOS-specific components).

## Usage Examples

### Basic Rendering

```kotlin
val snapshot = engine.snapshot.value ?: return

RenderNode(
    node = snapshot.screen.root,
    ctx = RenderContext(
        binding = BindingContext(
            state = snapshot.state,
            params = snapshot.params,
            data = snapshot.data
        ),
        onAction = { action, binding ->
            // Resolve bindings in action params
            val resolved = BindingResolver.resolveJson(
                JsonObject(action.params),
                binding
            )
            engine.dispatch(EngineAction(
                action.type,
                (resolved as? JsonObject)?.toMap() ?: action.params
            ))
        },
        onImpression = { node ->
            // Track analytics impression
            node.analytics?.onImpression?.let { name ->
                analytics.track(name, node.analytics.props)
            }
        }
    )
)
```

### Custom Component Registration

```kotlin
// Register custom component
ComponentRegistry.register("CustomCard") { node, ctx ->
    val title = node.props["title"]?.let { 
        BindingResolver.resolveJson(it, ctx.binding) 
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Text(
            text = (title as? JsonPrimitive)?.content ?: "",
            modifier = Modifier.padding(16.dp)
        )
    }
}

// Register defaults (includes custom components)
ComponentRegistry.registerDefaults()
```

## Binding Resolution

All props support binding expressions:

- **State bindings**: `${state.key}`
- **Parameter bindings**: `${params.id}`
- **Data bindings**: `${data.sourceId.path}`
- **Item bindings**: `${item.field}` (in LazyColumn templates)

## Action Handling

Actions are dispatched through `onAction` callback:

1. Action is resolved with current binding context
2. Bindings in action params are resolved
3. EngineAction is created and dispatched
4. Engine processes action (navigate, setState, etc.)

## Analytics

Analytics impressions are tracked through `onImpression` callback:

1. Component is rendered
2. `onImpression` is called with node
3. Analytics event is sent if configured

## Dependencies

- `xof-engine-spec`: NodeSpec models
- `xof-engine-runtime`: BindingContext, BindingResolver
- `compose`: Compose Multiplatform
- `compose.material3`: Material 3 components
- Platform-specific: Coil (Android) for Image component

## Best Practices

1. **Always resolve bindings** in action params before dispatching
2. **Register custom components** before calling `registerDefaults()`
3. **Handle null values** when resolving bindings
4. **Use proper JSON types** for props
5. **Test custom renderers** with various node configurations

## Testing

```kotlin
@Test
fun testComponentRegistration() {
    var rendered = false
    ComponentRegistry.register("TestComponent") { _, _ ->
        rendered = true
    }
    
    val node = NodeSpec(type = "TestComponent")
    val ctx = RenderContext(
        binding = BindingContext(emptyMap(), emptyMap(), emptyMap()),
        onAction = { _, _ -> }
    )
    
    // Render component
    // Assert rendered == true
}
```

---

*Last updated: Based on XoF Engine v1.0*


