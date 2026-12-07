package com.press.pdfeditor.model

enum class FormFieldType { TEXT, CHECKBOX, RADIO, CHOICE, SIGNATURE }

/**
 * One visible widget of an AcroForm field. A radio group or a field shown in several places has several
 * widgets sharing the same [fieldName]. Coordinates are fractions of the displayed page (0..1, top-left
 * origin), matching [Annotation] conventions.
 */
data class FormWidget(
    val id: String,
    val pageIndex: Int,
    val fieldName: String,
    val type: FormFieldType,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    /** Text value, or the selected option's display text for choice fields. */
    val value: String = "",
    /** Checkbox / radio: whether THIS widget is on. */
    val checked: Boolean = false,
    /** Checkbox / radio: the export value that turns this widget on. */
    val onValue: String? = null,
    /** Choice fields: display texts and the matching export values. */
    val options: List<String> = emptyList(),
    val optionValues: List<String> = emptyList(),
    val multiline: Boolean = false,
    val maxLength: Int = 0,
    val readOnly: Boolean = false,
    val required: Boolean = false,
    val password: Boolean = false
)

/** A change to apply to a form field. */
sealed class FormEdit {
    abstract val fieldName: String
    data class SetText(override val fieldName: String, val value: String) : FormEdit()
    data class SetChecked(override val fieldName: String, val checked: Boolean) : FormEdit()
    data class SelectRadio(override val fieldName: String, val onValue: String) : FormEdit()
    data class SetChoice(override val fieldName: String, val value: String) : FormEdit()
}
