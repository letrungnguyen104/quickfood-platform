# QuickFood coding guidance

- Use `.github/skills/quickfood-code-conventions/SKILL.md` for naming, layering, API, persistence, error-handling, and testing conventions. Follow the existing module's patterns where they differ from the guide.
- Treat source code, each module's `pom.xml`, and runtime configuration as the source of truth. `README.md` and `QuickFood_Microservice_Architecture.md` also describe planned or aspirational components; verify a feature exists before depending on it.
- Keep changes inside the owning service unless the behavior genuinely crosses a service boundary. Do not introduce shared database access between services.
- Select the relevant skill in `.github/skills/` for the task: project map, code conventions, Spring service feature, auth/JWT, cross-service integration, or Maven testing.
- Run the most focused verification available for every changed module and report any infrastructure or environment limitation explicitly.
