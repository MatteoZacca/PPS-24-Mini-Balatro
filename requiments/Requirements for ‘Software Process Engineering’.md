# Requirements for ‘Software Process Engineering’

# Must Feature

- *Domain Driven* Design
- Development process and *DevOps* practises
- Full-scale *automation* (*CI/CD*)
- Involve *2+ target platforms*
    - 2 targets are different if they run on a different runtime (e.g., native + JVM)
    - 2 targets are likely different if they use different build systems (but there are exceptions: Scala/sbt + Java/Gradle are not considered
    different targets)

# Quality Checklist

- **DVCS**
    - Adoption of a DVCS
    - Consistently following some commit convention (e.g. Conventional Commits)
    - Consistently following some branching/forking convention
    - The branching convention is adequate to the team size and type
    - Commits are consistent and coherent, i.e. only what should be committed together has been committed together
    - Reasonable, justified merging strategy

- **Versioning**
    - ~~Web API specifications (e.g. OpenAPI, Swagger), if any, are versioned~~
    - ~~Web server routes (if any) are versioned~~
    - <u>*Releases are versioned*</u>
    - <u>*Version numbers are computed automatically*</u>
    - <u>*Multiple releases exist*</u>
    

- **Project structure**
    - <u>*The project dependencies are formally declared*</u> (incl. locking where reasonable)
    - <u>*The project dependencies are updated automatically where possible*</u>
    - The project directory includes build automation
    - The build automation technology of choice is adequate for all the target platforms
    - <u>*All repositories have a clear `README.md` file describing their purpose and content*</u>

- **Licensing**
    - <u>*The project directory includes a LICENSE file, unless it is proprietary*</u>
    - The choice of the license is adequately motivated in the report
    

- **QA**
    - <u>*The code includes automatic tests*</u>
    - The code includes unit tests
    - The code includes integration tests
    - The code includes end-to-end / system tests
    - Integration or system tests exploit containerization (if applicable)
    - Test code supports parallel runs (runs do not conflict with each other)
    - Each test suite can be executed (in principle) even without CI/CD pipelines
    - A procedure for the computation of test coverage is in place, and the final coverage is reported and commented
    - Static analysis is in place

- **DevOps**
    - <u>*CI/CD pipelines in place*</u>
    - <u>*CI/CD matrices in place*</u>
    - The entire test suite is executed in CI/CD
    - <u>*Automatic release of software artifacts on target repositories (e.g., GitHub releases + artifact repositories for the target platforms)*</u>
    - If the project accepts contributions from third parties, correct pipeline configuration for pull requests coming from external owners
    

- **Domain-driven Design (DDD)**
    - <u>*Domain and bounded contexts have been clearly identified*</u>
    - <u>*Entities, value-objects, and aggregate roots*</u> have been adequately modelled according to DDD
    - <u>*Repositories / Services / Factories*</u> have been adequately modelled according to DDD
    - Exploitation of <u>*model-integrity patterns*</u> is adequately motivated
    - <u>*The overall design of the system reflects the hexagonal architecture*</u> (if applicable)

- **Requirements**
    - <u>*Requirements are clearly captured and categorized (e.g. functional vs. non-functional)*</u>
    - <u>*Scenarios are clearly described via **user stories***</u>
    - <u>*Definition of ‘done’ for each requirement*</u>
    

- **Multi-platform**
    - <u>*The project involves >= 2 target platforms*</u>
    - The dominant platform cannot be used for more than 75% of the overall project size
    - <u>*The project is organized in such a way that code targeting different platforms is clearly partitioned*</u>
    - Core domain entities spanning across multiple platforms are defined so as to minimize code duplication, while enforcing design coherence
    

- **AI exploitation**
    - <u>*The report clearly declares what GenAI has been used for and how*</u> (or that it was not used at all)
    - <u>*Each repository has an `AI-DECLARATION.md` file compliant with the convention*</u> ([https://ai-declaration.md/](https://ai-declaration.md/))
    - Each repository where GenAI was exploited via Agents has an `AGENTS.md` file compliant with the convention ([https://agents.md/](https://agents.md/))
    - Skills possibly exploited by your agents are documented and motivated in the report