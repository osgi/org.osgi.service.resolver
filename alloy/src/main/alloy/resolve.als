/**
 * The resolve context of a resolve operation.
 *
 * The resolver never matches requirements and capabilities itself, it asks the
 * resolve context for the capabilities that can satisfy a requirement and tries
 * them in the given order. The lists are therefore an input of a resolve
 * operation and nothing the model computes.
 *
 * Whether the lists are valid is described by the optional predicate
 * wellFormed. It is not a fact, so a scenario can use it or not.
 *
 * Spec: https://osgi.github.io/osgi/core/service.resolver.html (Resolve Context)
 * Spec: https://osgi.github.io/osgi/core/service.resolver.html#org.osgi.service.resolver.ResolveContext.findProviders-Requirement-
 */
module resolve

open util/sequniv
open resources

/**
 * The resolve context of the modelled resolve operation, one per instance.
 *
 * Requirements that are not effective for the operation (isEffective) are
 * ignored by the resolver, so they are not part of the model input at all.
 */
one sig ResolveContext {
	/**
	 * findProviders: the candidates for a requirement in order of preference,
	 * the first is the most preferred. The list can be empty.
	 */
	candidates : Requirement -> Int -> Capability
} {
	all r : Requirement | isSeq[r.candidates]
}

/** The candidates (findProviders) of the requirement, as a list from index to capability. */
fun findProviders[r : Requirement] : Int -> Capability {
	r.(ResolveContext.candidates)
}

/** The capabilities occurring in the candidates of the requirement, ignoring the order. */
fun candidateSet[r : Requirement] : set Capability {
	Int.(findProviders[r])
}

/**
 * The candidates are valid: every candidate of a requirement satisfies it.
 * The spec makes this a duty of the resolve context.
 */
pred wellFormed {
	all r : Requirement, c : candidateSet[r] | satisfies[c, r]
}

/**
 * The candidates are complete: every capability that satisfies a requirement
 * is a candidate of it, so a requirement has no candidates only if nothing
 * satisfies it.
 * The spec does not require this, a resolve context may hide capabilities,
 * which is why it is optional like wellFormed. Together they say the
 * candidates of a requirement are exactly the capabilities satisfying it.
 */
pred complete {
	all r : Requirement, c : Capability | satisfies[c, r] implies c in candidateSet[r]
}

run example {
	some r : Requirement | #findProviders[r] > 1
} for 3 Filter, 4 Dictionary, 3 Resource, 3 Capability, 2 Requirement, 4 Namespace, 6 Value, 3 Version, exactly 8 String, 3 Int
