# Alloy model of the OSGi Resolver specification

This module contains a formal model of the OSGi Resolver specification written in [Alloy](https://alloytools.org).
The model is built incrementally.
Every step is small, so that it is easy to review and to reason about.

The resolver specification builds on the Core Framework specification (module layer).
Where the model relies on the specification text, the Alloy source links to the relevant section of https://osgi.github.io/osgi/core/.
Where the specification is vague, incomplete or ambiguous, this is listed under *Specification notes* in the section of the module below.

## Build

The module is only part of the reactor when the `alloy` profile is active:

    mvn -Palloy verify

## Tests

Each model has a JUnit test class (e.g. `VersionsTest` for `versions.als`) that states what is expected from the model.
Tests either run a named `check` or `run` command of the model, or append a small snippet with an additional command, so the expectation is visible in the test name.
Every named command of a model must be used by its test class, otherwise the test fails.
The tests use the pure Java SAT4J solver and need Java 17 (required by Alloy).

## Modelling principles

* Scopes are small.
  A resolution problem usually involves only a handful of resources, so exact numbers do not matter, only whether values are distinguishable.
  For example, a version like `1234.567.89` is modelled as `1.0.0` unless a distinction is required.
* Only aspects relevant for resolution are modelled.
* The model follows the vocabulary of the Resolver specification: resources, capabilities and requirements.
  Bundles and manifest headers (e.g. `Provide-Capability` syntax) belong to the framework layer and are not modelled.
  The resolver only sees typed values.

## Modules

### `versions.als`

Spec: [Version](https://osgi.github.io/osgi/core/framework.module.html#i2655136), ordering in [`org.osgi.framework.Version`](https://osgi.github.io/osgi/core/framework.api.html#org.osgi.framework.Version).

* `Version` has the numeric parts `major`, `minor` and `micro`, all non-negative.
* The qualifier is omitted, it only breaks ties in the ordering.
* `lt` and `lte` order by `major`, then `minor`, then `micro`.
* `zero` is the default version `0.0.0`.
* Two versions with equal parts are the same atom.

Specification notes: none.

### `values.als`

Spec: [typed attributes](https://osgi.github.io/osgi/core/framework.module.html#i3306043) and the [comparison rules of filters](https://osgi.github.io/osgi/core/framework.module.html#framework.module.filtersyntax).

* `Value` is what an attribute can hold, its type decides how it compares.
* `StringValue` wraps the native Alloy `String`.
* `VersionValue` wraps a `Version` and is ordered like it.
* `equal`, `less` and `lessOrEqual` compare values.
  Values of different types never compare.

Not modelled: `Long`, `Double`, multi-valued attributes (`List`), ordering and substring matching of strings.

Specification notes:

* If capabilities of one namespace use different types for the same attribute, the spec only implies that comparison fails (result `false`).

### `namespaces.als`

Spec: [Resource API Specification](https://osgi.github.io/osgi/core/framework.resource.html) (6.3 Namespaces), API `Capability.getNamespace` and `Requirement.getNamespace`.

The namespace is the type of a capability and a requirement, they can only match when they are in the same namespace.

* `Namespace` has a `name`, e.g. `osgi.identity`, `osgi.wiring.package` or `osgi.ee`.
  The API exposes a namespace only as this string.
* Namespaces are unique by name.
* `PackageNamespace` and `BundleNamespace` are the definitions of `osgi.wiring.package` and `osgi.wiring.bundle`, both wiring namespaces.
* `WiringNamespace` groups the `osgi.wiring.*` namespaces (Java: `AbstractWiringNamespace`), which share the `mandatory` rule, see `resources.als`.

### `resources.als`

Spec: [Resource API Specification](https://osgi.github.io/osgi/core/framework.resource.html) (6.1 Introduction, 6.2 Resources, 6.3 Namespaces, 6.3.1 Matching), API `org.osgi.resource`.

* `Resource` declares its `capabilities` and `requirements`.
  Every capability and requirement is declared by exactly one resource (`declaringResource`).
* `Capability` has a `namespace` (see `namespaces.als`) and `attributes` (a `Dictionary` from `filters.als`).
  There is no generic directive map: directives that matter are typed fields of the capabilities that support them.
* `WiringCapability` is a capability in an `osgi.wiring.*` namespace and has the `mandatory` directive, a set of attribute names.
  Capabilities of the `osgi.wiring.*` namespaces are exactly the wiring capabilities.
* `Requirement` has the `namespace` as a string, like `Requirement.getNamespace`, and an optional `filter`.
  The resolver and the matching rules read nothing else from a requirement apart from the `resolution` and `cardinality` directives, which are added with the resolution step.
* A resource never declares the same capability or requirement twice (same namespace, attributes and `mandatory` for capabilities, namespace and filter for requirements).
  Since the API includes the resource in the equality, capabilities and requirements of different resources are never equal.
* `satisfies[c, r]`: the capability can satisfy the requirement.
  It has the namespace named by the requirement and the filter, if there is one, matches the attributes of the capability.
  A requirement without a filter is satisfied by every capability of the namespace.
  For a `WiringCapability` the filter must also use all its `mandatory` attributes (`names[f]` are the attribute names a filter compares).
* `capabilitiesIn` and `requirementsIn` look up what a resource declares in a namespace.
  Two requirements with structurally equal filters but different `Filter` atoms count as different, because filters are compared by atom.

Not modelled: the other directives, case insensitivity of attribute names, hosted capabilities and requirements.

Specification notes:

* The equality of capabilities and requirements is only stated in the API documentation ([`Capability.equals`](https://osgi.github.io/osgi/core/framework.api.html#org.osgi.resource.Capability.equals-Object-), [`Requirement.equals`](https://osgi.github.io/osgi/core/framework.api.html#org.osgi.resource.Requirement.equals-Object-)), not in the specification chapter.
* Because the declaring resource is part of the equality, a resolver can treat resources, capabilities and requirements as identity objects.
  This holds only if a resource never declares duplicates (same namespace, attributes and directives), which the specification does not state.
  The model assumes it.
* `Requirement.getResource()` may return `null` for synthesized requirements, which the Resolver specification does not mention.
  The resolver only handles requirements of resources, so the model requires a resource.
* The spec does not say that a mandatory attribute has to exist on the capability.
  The model requires it, as a capability could never match otherwise.
* The spec does not say what a requirement without `filter` directive matches.
  The model lets it match every capability of the namespace.
* Requirement attributes have no specified semantics and the resolver does not need them, so the model leaves them out.

#### Package and bundle capabilities

Spec for the typed capabilities: [osgi.wiring.package](https://osgi.github.io/osgi/core/framework.namespaces.html#framework.namespaces-wiring.package.namespace) and [osgi.wiring.bundle](https://osgi.github.io/osgi/core/framework.namespaces.html#framework.namespaces-wiring.bundle.namespace) namespace definitions, API `PackageNamespace`, `BundleNamespace` and `AbstractWiringNamespace`.

The capabilities of the two namespaces every resolve operation needs.
A capability is described by typed fields and its attributes are derived from them, so a scenario states what a bundle exports and no attribute dictionary has to be built by hand.

* `BundleWiringCapability` has the `bundleVersion` that all wiring capabilities of a bundle carry.
* `PackageCapability` is an exported package: `packageName`, `packageVersion` and `bundleSymbolicName`.
  Attributes: `osgi.wiring.package`, `version`, `bundle-symbolic-name` and `bundle-version`, all mandatory in the namespace definition.
* `BundleCapability` is a bundle that can be required: `symbolicName` and `bundleVersion`.
  Attributes: `osgi.wiring.bundle` and `bundle-version`.

Not modelled: further attributes of the `Export-Package` and `Bundle-SymbolicName` clauses, the other directives (`uses`, `include`, `exclude`, `singleton`, `fragment-attachment`, `deprecated`), requirement directives such as `visibility`, and `osgi.identity` and `osgi.wiring.host`.

Specification notes:

* The `mandatory` directive is listed as part of the matching rules for the `osgi.wiring.*` namespaces, but is declared only in the API documentation of `AbstractWiringNamespace`.

### `filters.als`

Spec: [Filter Syntax](https://osgi.github.io/osgi/core/framework.module.html#framework.module.filtersyntax), API [`Filter.matches(Map)`](https://osgi.github.io/osgi/core/framework.api.html#org.osgi.framework.Filter.matches-Map-).

A filter is generic and independent of resources: it matches a dictionary of typed values.
The module could live next to `versions.als` in a model of the core framework.

* `Dictionary` maps names to `Value`s, dictionaries with the same entries are the same dictionary.
* `Filter` has a `matches` relation to the dictionaries it matches, defined by the semantic facts.
  Filters are finite trees.
* `And`, `Or` (at least one operand) and `Not` combine filters.
* `Present`, `Equal`, `GreaterEq` and `LessEq` compare an entry, `attribute` is the name and `value` a typed `Value`.
* A comparison with a missing entry is false, so a `Not` of it matches.
* A version range such as `[a,b)` needs no model of its own: it is the filter `(&(version>=a)(!(version>=b)))`.
* Names are compared respecting case, like `Filter.matches(Map)` and `Filter.matchCase` do.
  The resolver specification calls `filter.matches(c.getAttributes())`.

Not modelled: substring and approximate (`~=`) matching, the case insensitive `Filter.match(Dictionary)`, multi-valued attributes.

Specification notes:

* The filter value is a string that the framework converts to the type of the compared attribute.
  The model expects the filter to have the right type from the start, so a filter value of another type than the attribute never matches.
  The specification behaves differently only for capabilities whose attribute has an unexpected type.
* Approximate matching is implementation specific.

### `resolve.als`

Spec: Resolve Context in the [Resolver Service Specification](https://osgi.github.io/osgi/core/service.resolver.html), [`ResolveContext.findProviders`](https://osgi.github.io/osgi/core/service.resolver.html#org.osgi.service.resolver.ResolveContext.findProviders-Requirement-) and [`isEffective`](https://osgi.github.io/osgi/core/service.resolver.html#org.osgi.service.resolver.ResolveContext.isEffective-Requirement-).

The resolver does not match requirements and capabilities itself.
It asks the resolve context for the capabilities that can satisfy a requirement and tries them in the given order.
The candidates are therefore an input of a resolve operation, not something the model computes.

* `ResolveContext` is a singleton: an instance of the model is one resolve operation on a set of resources.
* `candidates` is the model of `findProviders`: for each requirement a list of capabilities in order of preference, possibly empty.
  `findProviders[r]` gives the list as a relation from index to capability, `candidateSet[r]` ignores the order.
* `isEffective` is not modelled.
  The model assumes that a resource used in a resolve operation only declares requirements that are effective, so there is nothing to filter.
  Requirements that are not effective are simply left out of the input.
* `wellFormed` is an optional predicate, not a fact: every candidate of a requirement satisfies it (`satisfies` from `resources.als`).
  A concrete scenario can state its candidates directly, a generated world can ask for `wellFormed` to let Alloy find only valid contexts.

* `complete` is the optional counterpart: every capability that satisfies a requirement is one of its candidates.
  With `wellFormed` the candidates of a requirement are exactly the capabilities satisfying it, so a resolve only fails for a reason in the resources, not because the context hides a provider.
  It only looks at the capabilities of the instance, a context that knows fewer resources is not expressed.

Not modelled: the singleton rule of the resolve context.

Specification notes:

* The spec does not say if the list of candidates may contain duplicates, or has to contain all matching capabilities.
  The model allows both, `complete` is available for scenarios that want it.
* The `effective` directive is only the "primary use case" of `isEffective`, implementations are free to use any test.

### `wires.als`

Spec: [Resource API Specification](https://osgi.github.io/osgi/core/framework.resource.html) (Wire and declared Resources, Hosted Requirements and Capabilities), API [`Wire`](https://osgi.github.io/osgi/core/framework.api.html#org.osgi.resource.Wire).

A wire connects a requirement to a capability.
The result of a resolve operation is a set of wires, which wires are valid for a resolve operation is added in a later step.

* `Wire` has a `requirement`, a `capability`, the `requirer` and the `provider`.
  The requirer and provider are the resources hosting the requirement and the capability.
  Hosting is not modelled yet, so they are the declaring resources.
* Wires are equal if requirement, capability, requirer and provider are equal, so a connection is a single wire.
* `fromCandidates` is an optional predicate: every wire connects a requirement to one of its candidates (`findProviders`).
  Together with `wellFormed` it implies that the capability of a wire satisfies its requirement.

Not modelled: hosted requirements and capabilities (fragments), the rules that make a set of wires a valid resolution.

Specification notes:

* The spec does not forbid a resource wiring to itself, e.g. a bundle importing its own export.
  The model allows it.

### `resolution.als`

Spec: [Resolver](https://osgi.github.io/osgi/core/service.resolver.html), [Resource API Specification](https://osgi.github.io/osgi/core/framework.resource.html).

Alloy does not compute a resolve result, it describes when a result is valid.
A resolve operation is the search for an instance in which `valid` holds, and no instance means the resolve fails.

* `valid[toResolve, resolved]` holds if
  * all resources to resolve are resolved,
  * every requirement of a resolved resource has exactly one wire,
  * wires only exist for requirements of resolved resources and connect to a candidate of the resolve context,
  * the provider of every wire is resolved.
* `requirementsOf[res]` are the requirements declared by a resource.

Not modelled:

* optional resources (`getOptionalResources`), all resources to resolve are mandatory
* the `resolution` directive of requirements, all requirements are mandatory
* the `cardinality` directive, all requirements have cardinality single
* existing wirings (`getWirings`), hosted capabilities, fragments, `uses` constraints and singletons

Specification notes:

* The spec does not say whether a resolver must resolve as many optional resources as possible.
  A maximality condition could be stated later, but needs a decision on what the spec requires.

### Examples

The modules in `src/main/alloy/examples` apply the model to concrete scenarios.
They name their atoms and fix all inputs, so each `run` is a question like "can this resolve?".
Tests assert the expected answer, so a change of the model that alters an example is noticed.

`examples/imports.als`: one bundle exports package `p` in version 1.0.0 and three bundles import it.
The commands assume a well formed and complete resolve context.

* The importer with a matching filter resolves with one wire to the exporter.
* The importer asking for version 2.0.0 or higher cannot be resolved, there is no valid result.
* The importer asking for another package cannot be resolved either.

What the examples show about the model:

* Validity is relative to the resolve context.
  The candidate lists are an input, so `valid` alone does not say that a resource with a satisfiable requirement must resolve.
  The example therefore assumes `wellFormed` and `complete`.
* The resolved set is not minimal.
  A resource that nobody needs can be part of a valid result, which a resolver would not produce.
  Whether a model needs minimality depends on what is to be proven.
