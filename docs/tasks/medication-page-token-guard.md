# Medication page-token guard

Make Health Connect medication import stop safely if the provider repeats a page token.

## Scope

- Track page tokens while reading medication resources.
- Stop with a clear failure rather than refetching a repeated page indefinitely.
- Preserve existing parsing, source mapping, ordering, and error handling.

## Acceptance criteria

- A repeated page token terminates the import with an error.
- Normal pagination still returns all medication summaries.
- Tests cover both normal pages and a repeated token.

## Implementation status

Medication paging now tracks tokens and throws on a repeat; unit tests cover distinct tokens and the repeated-token failure.
