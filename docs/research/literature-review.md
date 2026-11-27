# Literature Review

> Version: 0.1 | Status: Draft for team review | Baseline: approved StudyRoute proposal and NIBM PDSA coursework brief.

## 1. Purpose and method

The approved proposal [P1] identifies problems in coordinating academic tasks, deadlines, study time and prerequisite learning. The assessment brief [B1] requires a mini research study and two to three innovations justified against existing tools. This preliminary review examines three academic publications and six products through published articles and official documentation. It is not a systematic review or a hands-on product benchmark.

## 2. Academic foundation

Panadero (2017) [A1] reviews models of self-regulated learning, including planning, monitoring and evaluation. This motivates StudyRoute's planning and progress feedback, but does not demonstrate that StudyRoute itself improves learning outcomes.

Panadero et al. (2017) [A2] examine student self-assessment in relation to self-regulated learning and self-efficacy. This supports collecting self-assessed confidence as a reflective input. Confidence must not be treated as a verified test of mastery.

Chanaa and El Faddouli (2024) [A3] investigate learning-object recommendations using concept prerequisites and metadata. Their work supports the relevance of prerequisite-aware recommendations. StudyRoute instead uses student-defined relationships, graph ordering and scheduling constraints; it does not reproduce their recommendation model.

## 3. Existing tools

MyStudyLife [C1, C9] provides academic scheduling, assignments, exams and revision planning. Todoist [C2, C3] supports prioritization and planned task dates. Google Calendar [C4] organizes tasks within a calendar. These capabilities are useful, but the reviewed materials do not establish an explicit academic prerequisite graph driving task eligibility.

Anki [C5] supports review intervals and spaced repetition. It addresses retention rather than the complete academic dependency and deadline problem in this proposal. roadmap.sh [C6] supplies interactive learning pathways and progress tracking, so a learning pathway alone is not sufficient novelty. Motion [C7, C8] already reschedules tasks using deadlines, duration, priority and availability, so adaptive scheduling alone is also not sufficient novelty.

The comparative evidence and planned tests are documented in [competitor-analysis.md](competitor-analysis.md).

## 4. Research gaps and innovations

| Gap to investigate | Proposed response | Validation evidence |
|---|---|---|
| Task schedules may not enforce student-defined academic prerequisite relationships. | Graph-based route generator with cycle rejection and blocked-topic explanations. | Multi-prerequisite ordering and cycle tests. |
| A missed task or low confidence score does not by itself identify downstream foundational dependencies. | Debt detection using dependency impact and min-heap ranking of eligible revision activities. | Incomplete foundation, low-confidence and heap extraction tests. |
| Adaptive scheduling does not necessarily expose a separate academic dependency-aware what-if comparison. | Non-destructive scenario recalculation with deadline and availability checks. | Missed session, reduced time, infeasible deadline and discard tests. |

## 5. Proposed value

The differentiator to evaluate is the combined workflow: students define dependencies, identify unfinished foundational learning, prioritize recovery and compare alternative schedules without modifying the original plan. This is a proposed benefit over the reviewed use cases, not a claim of worldwide uniqueness.

## 6. Limitations and next actions

- The evidence is based on official documentation and published articles, not direct product use. Product capabilities may differ by subscription and change over time.
- Each member should perform and record the relevant competitor test scenarios; mark unavailable features as unverified rather than absent.
- No evidence yet establishes that StudyRoute improves grades, retention or productivity. Validate algorithm correctness, usability and feasible planning before making effectiveness claims.
- Use the references in [references.md](references.md), then adapt the review into the individual five-page report limit specified by the brief.
