# SonarPennyLane output reference

## 31 registered file metrics

All registered metrics are integer values. Availability depends on trace completeness and the scope of each measurement. The TSV uses the symbol shown in the second column. Respect exact casing. A single functional unit or instance can yield a scalar. Multiple units or instances can yield only scoped rows. Do not sum those rows to manufacture a file value.

| SonarQube key | Symbol | Definition and unit |
| --- | --- | --- |
| `spl_cd` | CD | Depth in logical layers of the eligible unitary trace. |
| `spl_parallel_layers` | parallel_layers | Layers containing more than one unitary operation. |
| `spl_npue` | NPUE | Unitary gate occurrences with quantum operands. |
| `spl_np_cp1` | NP_CP1 | Gates on at least three operands, including controls. |
| `spl_np_cp2` | NP_CP2 | Gates on two operands, including controls. |
| `spl_np_cp3` | NP_CP3 | Gates on one operand. |
| `spl_nq_mfin` | NQ_MFIN | Used wires with unconditional final measurement and retained result. |
| `spl_nmi` | NMI | Intermediate measurement events with subsequent wire use or result dependency. |
| `spl_nodm` | NODM | Subsequent operations on a path following measurement. |
| `spl_irq_analiz_napp` | IRQ_ANALIZ_NAPP | Applicable analyzability rule opportunities within a verified unit. |
| `spl_irq_analiz_nirq` | IRQ_ANALIZ_NIRQ | Violations among the applicable analyzability opportunities. |
| `spl_n` | N | Effective dependency graph nodes. |
| `spl_e` | E | Distinct directed dependency edges. |
| `spl_p` | P | Weakly connected components of the dependency graph. |
| `spl_c` | C | Distinct quantum control wires. |
| `spl_igdq` | IGDQ | Elementary dependency graph index E − N + 2P + C. This integer is not a property score. |
| `spl_nrec` | NREC | Distinct effectively used wires in the analyzed trace. |
| `spl_quantum_source_statements` | quantum_source_statements | Distinct recognized operation sites in the QNode and supported calls. |
| `spl_npc_q` | NPC_Q | Eligible three-operation windows in local segments. |
| `spl_npd_q` | NPD_Q | Eligible windows with a disjoint normalized match. |
| `spl_opd_q` | OPD_Q | Distinct operation occurrences covered by duplicate windows. |
| `spl_opt_q` | OPT_Q | Evaluable logical operations in the duplication analysis. |
| `spl_ncpa` | NCPA | Maximal candidate pattern classes with parameter variation. |
| `spl_ncpr` | NCPR | Candidate classes with distinct configurations at a common sequence of source sites. |
| `spl_ncpd` | NCPD | Classes demonstrating multiple configurations of one implementation. This profile uses the same witness as NCPR. |
| `spl_o` | O | Local operation count per scope instance. |
| `spl_d` | D | Local dependency depth in layers per scope instance. |
| `spl_nufq` | NUFQ | Participating functional units in the recovered interaction graph. |
| `spl_npi` | NPI | Distinct neighboring units per unit, excluding self. |
| `spl_npe` | NPE | Local operations touching a resource shared with another unit. |
| `spl_nopslocal` | NOPSLOCAL | Local operations accumulated for a functional unit. |

Gate groups use arity. They do not estimate implementation cost. The elementary graph index is distinct from historical cyclomatic complexity. Reuse candidates alone do not establish reuse or a violation. Declared width (CW), ancilla counts (NAnc, N_Anc_named, N_Anc_typed) and the IRQ_REUT and IRQ_PROB families have no registered scalar here. IRQ_MODUL and IRQ_MODIF also have no scalar registration.

## Rule coverage

Only the two rows marked **Issue and evidence** are registered SonarQube rules. Their repository key is `pennylanesubset`. Issue emission requires activation in the current Python profile. All other entries describe evidence or limits of the model projection. They cannot be enabled as additional SonarQube rules.

| ID | Check or opportunity | Treatment |
| --- | --- | --- |
| QCR01 | Repeated measurement without a qualifying state change | Evidence |
| QCR02 | Unnecessary additional classical register | Outside scope |
| QCR03 | Unused declared qubit | Outside scope |
| QCR04 | Inappropriate structural insertion | Outside scope |
| QCR05 | Discarded composition result | Outside scope |
| QCR06 | Public API import binding | Evidence for recognized imports |
| QCR07 | Gate after optimized transpilation | Outside scope |
| QCR08 | API lifecycle | Issue and evidence for device shots and set_shots |
| QCR09 | Disjoint repeated unitary window | Issue and evidence |
| QCR10 | Parameter variation and reuse candidates | Observation only, never a violation |
| QCR11 | Encapsulation of reused subcircuits | Unresolved, review required |
| QCR12 | Missing required seed | Unresolved, review required |
| QCR13 | Uncontrolled extension randomness | Outside scope |

## Reading evidence

The tab-separated output is a projection for inspection. Interpret the key before reading the value-or-line column. For a metric the number is a value, for a rule it may be a source location. The witness may identify an operation, unit, import or site. Group records by both path hash and source hash. Preserve the SDK profile and scan identity alongside the file.

| State or condition | Interpretation |
| --- | --- |
| RESOLVED | Supported analysis or a measured integer. Zero is observed only when explicitly supplied. |
| PARTIAL | Use only the available measurements. Coverage differs by readout form. |
| OBSERVED / SCOPED | A fact or a value tied to a specific scope. |
| COMPLIANT / VIOLATION | Outcome at a known applicable opportunity. |
| EMPTY_POPULATION | Verified absence of relevant events in this scope. No automatic score. |
| NOT_APPLICABLE | Outside the declared scientific or technological scope. |
| UNRESOLVED / INDETERMINATE | Evidence insufficient to resolve a construct or a metric. |
| SDK_INCOMPATIBLE | A recognized incompatibility with a selected profile when reported. |
| No row | A skipped file, unavailable instrument or missing output must be investigated separately. |
| Scanner or background task failure | Technical failure. Reject the run as a source of measurements. |

Analysis status and individual metric status can differ. The external evaluator alone determines whether an empty population permits a conventional score and whether two implementations can be compared.
