package nrw.openbert.backend.parldata.adapter.inbound.api.controller.parldata.v1

import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.media.Schema
import nrw.openbert.backend.parldata.application.port.outbound.repository.ResolvedBodyRepository
import nrw.openbert.backend.parldata.domain.entity.resolved.ResolvedBody
import org.springframework.context.annotation.Configuration
import org.springframework.core.MethodParameter
import org.springframework.http.HttpStatus
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.context.request.RequestAttributes
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.HandlerMapping
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.util.UUID

@Target(AnnotationTarget.VALUE_PARAMETER)
@Parameter(
    `in` = ParameterIn.PATH,
    description = "OpenBERT OParl body UUID or slug",
    required = true,
    schema = Schema(type = "string"),
)
annotation class BodyPathVariable

@Configuration(proxyBeanMethods = false)
class ResolvedBodyArgumentResolver(
    private val resolvedBodyRepository: ResolvedBodyRepository,
) : HandlerMethodArgumentResolver,
    WebMvcConfigurer {
    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) {
        resolvers.add(this)
    }

    override fun supportsParameter(parameter: MethodParameter): Boolean =
        parameter.parameterType == ResolvedBody::class.java &&
            parameter.hasParameterAnnotation(BodyPathVariable::class.java)

    override fun resolveArgument(
        parameter: MethodParameter,
        mavContainer: ModelAndViewContainer?,
        webRequest: NativeWebRequest,
        binderFactory: WebDataBinderFactory?,
    ): ResolvedBody {
        val pathVariables =
            webRequest.getAttribute(
                HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE,
                RequestAttributes.SCOPE_REQUEST,
            ) as? Map<*, *>
        val name = checkNotNull(parameter.parameterName) { "Cannot determine body parameter name for $parameter" }
        val identifier = checkNotNull(pathVariables?.get(name) as? String) { "Missing path variable '$name'" }
        val bodyId = runCatching { UUID.fromString(identifier) }.getOrNull()
        val bodyById = bodyId?.let { resolvedBodyRepository.findById(it).orElse(null) }
        return bodyById ?: resolvedBodyRepository.findBySlug(identifier)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Body $identifier does not exist.")
    }
}
