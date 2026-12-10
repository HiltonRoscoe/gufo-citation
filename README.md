# gUFO citation vocabulary

Shared vocabulary for a bibliographic citation record between gUFO specification ontologies. Version 0.1.0-SNAPSHOT.

Ontology IRI: `https://hiltonroscoe.com/ns/gufo/citation#`

Prefix: `cit`

Source file: `ontology/gufo-citation.ttl`. The jar copies that file to `com/hiltonroscoe/gufo/citation/gufo-citation.ttl`. Artifact `com.hiltonroscoe.gufo:gufo-citation`.

The file declares the citation-record properties and the source-copy and locator properties. It contains no classes and no individuals. The vocabulary specializes no published document, legal, or bibliographic class.

Published bibliographic terms record one edition of the resource that carries the property. This vocabulary records two edition strings: one on the referenced publication, and one on the ontology document that models a publication. A single SPARQL pattern can then see that the cited edition and the modeled edition differ.

## Terms

| Local name | Kind |
|---|---|
| `citedEdition` | datatype property, functional, range `xsd:string`, no domain |
| `modeledBy` | object property, no domain, no range |
| `modeledEdition` | datatype property, functional, range `xsd:string`, no domain |
| `hasSource` | object property, not functional, no domain, no range |
| `sourceDigest` | datatype property, functional, range `xsd:string`, no domain |
| `cachePath` | datatype property, functional, range `xsd:string`, no domain |
| `canonicalUrl` | datatype property, functional, range `xsd:anyURI`, no domain |
| `mediaType` | datatype property, functional, range `xsd:string`, no domain |
| `evaluationCopy` | datatype property, functional, range `xsd:boolean`, no domain |
| `xpathContext` | datatype property, functional, range `xsd:string`, no domain |
| `locator` | annotation property |
| `locatedIn` | annotation property |

`citedEdition` is the edition a citing specification names for a referenced publication.

`modeledBy` points from that publication to the ontology document that models a publication. The object is the ontology IRI. The link imports nothing, and it leaves the two edition strings independent.

`modeledEdition` is the edition of the publication that the ontology document models. It is the publication's edition, separate from the ontology's own version.

`hasSource` points from a publication to a source copy. One publication may have several copies, such as an XML file and an HTML file.

`sourceDigest` is `sha256:` and 64 lowercase hexadecimal digits. The hash is of the file's raw bytes. Newlines are not normalized.

`cachePath` is a repository-relative path with forward slashes and no `..` segment. It tells a local viewer which file to open.

`canonicalUrl` is recorded only when a retrieval of that URL returns the hashed bytes. A dated W3C technical-report URL can qualify. An undated "latest version" URL does not, and neither does a catalogue page.

`mediaType` is `application/xml`, `application/xhtml+xml`, `text/html`, `text/plain`, or `application/pdf`.

`evaluationCopy` is true on the one copy of a publication whose tree locators are evaluated.

`xpathContext` is a single string of `prefix=iri` pairs separated by whitespace. It resolves prefixes in a `xpath()` locator on that copy. No value means the expression uses no prefixes.

`locator` is one string on a clause individual in the specification repository: `element(ncname)` or `xpath(...)`. `element()` is the XPointer element() scheme used as an identifier. The viewer resolves the NCName against `xml:id`, then against a no-namespace `id`, and does not load a DTD. `xpath()` is an XPath 1.0 expression, the text between the parentheses, and it must return one element. A locator is legal only when the evaluation copy is `application/xml` or `application/xhtml+xml`.

`locatedIn` is the source-copy individual with `evaluationCopy` true.

The properties have no domain. The specification ontology keeps its own publication classes and its own ontology-document class. A record that uses the same three edition triples with a class as subject still matches the query below. Source-copy individuals stay in the citation-record module. This vocabulary declares none.

## Shape

One graph shape, written in the citation-record module of the citing specification. The individuals stay in that repository. This vocabulary does not declare them.

```turtle
@prefix cit: <https://hiltonroscoe.com/ns/gufo/citation#> .

<https://hiltonroscoe.com/ns/gufo/dsssl#isoIec10744>
    cit:citedEdition "1992" ;
    cit:modeledBy <https://hiltonroscoe.com/ns/gufo/hytime#> .

<https://hiltonroscoe.com/ns/gufo/hytime#>
    cit:modeledEdition "1997" .
```

In that record the cited edition is 1992 and the ontology document models 1997. The citation-record module does not `owl:imports` the HyTime ontology.

## SPARQL

Load the citation-record graphs together. One pattern matches every specification that uses these IRIs:

```sparql
PREFIX cit: <https://hiltonroscoe.com/ns/gufo/citation#>

SELECT ?publication ?citedEdition ?ontology ?modeledEdition
WHERE {
  ?publication cit:citedEdition ?citedEdition ;
               cit:modeledBy ?ontology .
  ?ontology cit:modeledEdition ?modeledEdition .
}
```

`FILTER ( STR(?citedEdition) != STR(?modeledEdition) )` keeps the rows where the two editions differ. Equal strings are a valid record when the citing specification names the edition the ontology models.

## Use from a specification ontology

Import this ontology from the citation-record module only. A reasoned spine does not `owl:imports` this ontology. The properties are bookkeeping and are not part of the domain T-box. This is the same rule as the coverage vocabulary (`https://hiltonroscoe.com/ns/gufo/coverage#`): the reasoned spine leaves the bookkeeping vocabulary out of its imports.

The citation-record module may import the specification spine. The spine does not import this vocabulary, so these properties stay out of the spine's reasoner.

Publication classes, a cites property, and `alignsWith` stay in the specification ontology and in gUFO-markup. This vocabulary declares none of them.

## Event-B

Read with `skills/eventb-spec-reading/SKILL.md`. This vocabulary stays in OWL. No Event-B context, machine, coverage registry, or Rodin save is added.

The way in is a coverage leaf's `cov:clauseNumber`, then that clause in the edition under `references/`. This repository has no coverage leaf and no edition under `references/`. A missing leaf uses the closure fallback: collect the classes, in an ontology document under `ontology/`, whose `cov:clauseNumber` equals the clause. `ontology/gufo-citation.ttl` is the only such document. It declares `https://hiltonroscoe.com/ns/gufo/citation#` and imports nothing. It declares no class, so the fallback collects no class. The sentence is `recorded`, and the rationale lists that document IRI: `https://hiltonroscoe.com/ns/gufo/citation#`. The procedure stops there. It writes Camille for a Transition that has passed the conflict check, and no passage reaches that step. There is no machine. The OWL file is the whole formalization, and this repository generates no proof obligations.

`cit:citedEdition`, `cit:modeledBy`, and `cit:modeledEdition` are the edition record in that file. `cit:hasSource`, the source-copy datatype properties, `cit:locator`, and `cit:locatedIn` are in the same file. A citation is not an import. The properties have no domain. The file declares no class, so the fallback still collects no class. Individuals that use the properties stay in the specification repository.

## Build

Java 25. OWL API 5.1.20 and HermiT 1.4.5.519 are test dependencies. The jar has no runtime dependency.

```powershell
.\mvnw.cmd test
```

## CI

GitHub Actions runs the same gate on every pull request and push to `master` (`gate / gate` is the required check). Local: `.\mvnw.cmd test` — identical to what CI runs.
