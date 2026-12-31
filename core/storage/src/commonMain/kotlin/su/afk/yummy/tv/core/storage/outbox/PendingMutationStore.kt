package su.afk.yummy.tv.core.storage.outbox

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import su.afk.yummy.tv.core.preferences.api.currentAccountDataOwner

@OptIn(ExperimentalCoroutinesApi::class)
internal class PendingMutationStore(
    private val dao: PendingMutationDao,
    private val owner: Flow<Int>,
) : PendingMutationOutbox {

    override suspend fun enqueue(
        type: String,
        payloadJson: String,
    ) {
        dao.insert(
            PendingMutationEntry(type = type, payloadJson = payloadJson, ownerId = owner.currentAccountDataOwner()),
        )
    }

    override suspend fun pending(): List<PendingMutationEntry> = dao.all(owner.currentAccountDataOwner())

    override suspend fun remove(id: Long) = dao.delete(id)

    override suspend fun recordAttemptFailure(id: Long) = dao.incrementAttempt(id)

    override fun observeCount(): Flow<Int> = owner.flatMapLatest(dao::observeCount)
}
