package su.afk.yummy.tv.feature.collection.ui.tv.view.header

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.CollectionAuthorChip
import su.afk.yummy.tv.domain.collection.model.CollectionDetail
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_description_less
import su.afk.yummy.tv.feature.collection.resources.collection_description_more
import su.afk.yummy.tv.feature.collection.resources.collection_edit
import androidx.compose.ui.res.stringResource as androidStringResource

@Composable
internal fun CollectionHeaderExpandedDescription(
    paragraphs: List<AnnotatedString>,
    isDescriptionExpanded: Boolean,
    isDescriptionTruncated: Boolean,
    isOwner: Boolean,
    titleFocusRequester: FocusRequester?,
    firstParagraphFocusRequester: FocusRequester,
    lastParagraphFocusRequester: FocusRequester,
    detailsFocusRequester: FocusRequester,
    editFocusRequester: FocusRequester,
    likeFocusRequester: FocusRequester,
    onToggleExpanded: () -> Unit,
    paragraphContent: @Composable (AnnotatedString, Modifier) -> Unit,
) {
    if (isDescriptionExpanded) {
        paragraphs.forEachIndexed { index, paragraph ->
            paragraphContent(
                paragraph,
                Modifier
                    .then(
                        if (index == 0) {
                            Modifier.focusRequester(firstParagraphFocusRequester).focusProperties {
                                up = titleFocusRequester ?: FocusRequester.Default
                            }
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (index == paragraphs.lastIndex) {
                            Modifier.focusRequester(lastParagraphFocusRequester).focusProperties {
                                down = detailsFocusRequester
                            }
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }

    if (isDescriptionTruncated || isDescriptionExpanded) {
        OutlinedButton(
            onClick = onToggleExpanded,
            modifier = Modifier
                .padding(start = 8.dp, top = 4.dp)
                .focusRequester(detailsFocusRequester)
                .focusProperties {
                    if (isDescriptionExpanded && paragraphs.isNotEmpty()) {
                        up = lastParagraphFocusRequester
                    } else if (titleFocusRequester != null) {
                        up = titleFocusRequester
                    }
                    right = if (isOwner) editFocusRequester else FocusRequester.Cancel
                    down = likeFocusRequester
                },
        ) {
            Text(
                stringResource(
                    if (isDescriptionExpanded) {
                        Res.string.collection_description_less
                    } else {
                        Res.string.collection_description_more
                    },
                ),
            )
        }
    }
}

@Composable
internal fun CollectionHeaderSideColumn(
    collection: CollectionDetail,
    hasAuthor: Boolean,
    isOwner: Boolean,
    isMutationLoading: Boolean,
    editFocusRequester: FocusRequester,
    deleteFocusRequester: FocusRequester,
    titleFocusRequester: FocusRequester?,
    downFocusRequester: FocusRequester?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (hasAuthor) {
            CollectionAuthorChip(
                nickname = collection.ownerNickname,
                avatarUrl = collection.ownerAvatarUrl,
                avatarSize = 36.dp,
            )
        }
        if (isOwner) {
            OutlinedButton(
                onClick = onEdit,
                enabled = !isMutationLoading,
                modifier = Modifier
                    .focusRequester(editFocusRequester)
                    .focusProperties {
                        if (titleFocusRequester != null) left = titleFocusRequester
                        down = deleteFocusRequester
                    },
            ) {
                Text(stringResource(Res.string.collection_edit))
            }
            OutlinedButton(
                onClick = onDelete,
                enabled = !isMutationLoading,
                modifier = Modifier
                    .focusRequester(deleteFocusRequester)
                    .focusProperties {
                        if (titleFocusRequester != null) left = titleFocusRequester
                        up = editFocusRequester
                        if (downFocusRequester != null) down = downFocusRequester
                    },
            ) {
                Text(androidStringResource(su.afk.yummy.tv.core.designsystem.R.string.common_delete))
            }
        }
    }
}
