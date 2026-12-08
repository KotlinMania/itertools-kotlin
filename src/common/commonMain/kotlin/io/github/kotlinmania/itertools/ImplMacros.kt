// port-lint: source impl_macros.rs
package io.github.kotlinmania.itertools

// Implementation's internal macros

private const val DEBUG_FMT_FIELDS_TEMPLATE: String = "fun fmt(this, f:.std.fmt.Formatter) ->.std.fmt.Result { f.debugStruct(stringify(\$tyname)) \$(.field(stringify(\$(\$field).+), this.\$(\$field).+)) *.finish() }"

private const val CLONE_FIELDS_TEMPLATE: String = "fun clone(this) -> Self { Self { \$(\$field: this.\$field.clone(),) * } }"

private const val IGNORE_IDENT_TEMPLATE: String = "\$(\$t) *"

private const val COUNT_IDENT_TEMPLATE: String = "0"

private const val COUNT_IDENT_TEMPLATE_1: String = "1 + countIdent(\$(\$i) *)"

internal fun debugFmtFields(tyname: String = "", field: String = ""): String =
    arrayOf("\$tyname" to tyname, "\$field" to field).fold(DEBUG_FMT_FIELDS_TEMPLATE) { acc0, (k0, v0) -> acc0.replace(k0, v0) }

internal fun cloneFields(field: String = ""): String =
    CLONE_FIELDS_TEMPLATE.replace("\$field", field)

internal fun ignoreIdent(id: String = "", t: String = ""): String =
    if (id.isEmpty()) {
        IGNORE_IDENT_TEMPLATE.replace("\$t", t)
    } else {
        IGNORE_IDENT_TEMPLATE.replace("\$t", t)
    }

internal fun countIdent(i0: String = "", i: String = ""): String =
    when {
        i0.isNotEmpty() && i.isNotEmpty() -> COUNT_IDENT_TEMPLATE_1.replace("\$i", i)
        else -> COUNT_IDENT_TEMPLATE
    }
