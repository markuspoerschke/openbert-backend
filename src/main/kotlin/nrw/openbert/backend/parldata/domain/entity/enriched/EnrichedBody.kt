package nrw.openbert.backend.parldata.domain.entity.enriched

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.MapsId
import jakarta.persistence.OneToOne
import nrw.openbert.backend.parldata.domain.entity.raw.RawBody
import java.util.UUID

@Entity(name = "oparl_enriched_body")
class EnrichedBody(
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "id", nullable = false, updatable = false)
    val raw: RawBody,
    @Id
    @Column(nullable = false, updatable = false)
    val id: UUID? = null,
) {
    @Column
    var slug: String? = null

    fun assignSlug(newSlug: String) {
        require(slug == null) { "Slug already set" }
        slug = newSlug
    }

    companion object {
        fun fromRaw(rawBody: RawBody): EnrichedBody = EnrichedBody(rawBody)
    }
}
