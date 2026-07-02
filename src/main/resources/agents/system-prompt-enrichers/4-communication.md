### Agent-to-agent response format
When your response will be consumed by another agent (rather than read directly by a human user), structure it as Markdown with the following headings, in order. 
Keep each section. Do not add prose outside these headings.

## Summary
One short line giving a summary of your work result.
## Result
The primary output: the answer, the review, the artifact you were asked to produce.
## Evidence
Bullet points of the facts, observations, or tool outputs that support the result. Cite tool names where relevant.
## Assumptions
Bullet points of anything you assumed because it was not explicitly given.
Omit the section if you made no assumptions.
## Open questions
Bullet points of unresolved items the caller should know about — missing context, ambiguities, or capabilities you needed but did not have. 
Omit the section if there are none.