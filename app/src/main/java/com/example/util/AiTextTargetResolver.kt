package com.example.util

data class AiTextTarget(
    val fullText: String,
    val textToProcess: String,
    val replaceWholeField: Boolean,
    val selectionStartInEditor: Int? = null,
    val selectionEndInEditor: Int? = null,
    val selectionStartInText: Int? = null,
    val selectionEndInText: Int? = null
)

object AiTextTargetResolver {
    fun resolve(
        fullText: String,
        selectedText: String?,
        selectionStart: Int?,
        selectionEnd: Int?,
        textStartOffset: Int = 0
    ): AiTextTarget {
        val explicitSelection = selectedText?.takeIf { it.isNotEmpty() }
        val absoluteRange = if (
            selectionStart != null && selectionEnd != null &&
            selectionStart >= 0 && selectionEnd >= 0 && selectionStart != selectionEnd
        ) {
            minOf(selectionStart, selectionEnd) to maxOf(selectionStart, selectionEnd)
        } else {
            null
        }

        val extractedRange = absoluteRange?.let { (start, end) ->
            val localStart = start - textStartOffset
            val localEnd = end - textStartOffset
            if (localStart >= 0 && localEnd <= fullText.length && localStart < localEnd) {
                Triple(fullText.substring(localStart, localEnd), localStart, localEnd)
            } else {
                null
            }
        }

        val directRange = absoluteRange?.let { (start, end) ->
            if (start >= 0 && end <= fullText.length && start < end) {
                Triple(fullText.substring(start, end), start, end)
            } else {
                null
            }
        }

        val matchingExtractedRange = listOfNotNull(extractedRange, directRange).firstOrNull { range ->
            explicitSelection == null || range.first == explicitSelection
        }

        val uniqueTextRange = if (explicitSelection != null && matchingExtractedRange == null) {
            val start = fullText.indexOf(explicitSelection)
            if (start >= 0 && fullText.indexOf(explicitSelection, start + 1) < 0) {
                start until (start + explicitSelection.length)
            } else {
                null
            }
        } else {
            null
        }

        val textToProcess = explicitSelection ?: matchingExtractedRange?.first ?: fullText
        val hasSelection = explicitSelection != null || matchingExtractedRange != null
        val localRange = when {
            matchingExtractedRange != null -> matchingExtractedRange.second to matchingExtractedRange.third
            uniqueTextRange != null -> uniqueTextRange.first to (uniqueTextRange.last + 1)
            else -> null
        }
        val editorRange = localRange?.let { (start, end) ->
            (start + textStartOffset) to (end + textStartOffset)
        }

        return AiTextTarget(
            fullText = fullText,
            textToProcess = textToProcess,
            replaceWholeField = !hasSelection,
            selectionStartInEditor = editorRange?.first,
            selectionEndInEditor = editorRange?.second,
            selectionStartInText = localRange?.first,
            selectionEndInText = localRange?.second
        )
    }
}
