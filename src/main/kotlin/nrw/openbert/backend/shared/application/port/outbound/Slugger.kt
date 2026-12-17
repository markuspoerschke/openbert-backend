package nrw.openbert.backend.shared.application.port.outbound

interface Slugger {
    fun slug(input: String): String
}
