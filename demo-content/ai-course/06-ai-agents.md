---
title: AI Agents and Agentic Workflows
pdf: Generative AI - 06 AI Agents.pdf
brand: Generative and Responsible AI
disclaimer: Selected and shortened for the KnowGauge sample library. Contains public sector information licensed under the Open Government Licence v3.0 (nationalarchives.gov.uk/doc/open-government-licence/version/3), © Crown copyright. Contains text from Generative AI for Beginners, Copyright (c) Microsoft Corporation, used under the MIT License: Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions: The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
---

# AI Agents and Agentic Workflows

**In this chapter:**

- What are AI agents?
- When to use agents
- Agentic AI: benefits, risks and mitigations
- Agentic workflows
- Integrated agents
- Other frameworks you may meet
- Responsible AI: keep people in control
- Key takeaways

## 1. What are AI agents?

**AI agents allow large language models (LLMs) to perform tasks by giving them access to state and tools.**

**Large language model** - The model interprets a request and proposes the next action.

**State** - Conversation history, tool results and application data provide context for the next turn. State is not the same as model training, and it does not automatically survive a process restart.

**Tools** - Functions, search services, APIs or other agents perform specific tasks. The model requests a tool call; your application or the service executes it. Giving a model a tool does not give it permission to bypass your application's access controls.

## 2. When to use agents

Agents are useful when the next step depends on information discovered during a task. An education assistant might retrieve course guidance, check lesson prerequisites and ask a learner a clarifying question. A support agent might diagnose a problem and draft a ticket for a person to approve.

Use ordinary code for a fixed calculation or predictable sequence. Use retrieval and a single model call when you only need an answer grounded in documents. Multiple agents add latency, cost and failure modes: start with one and add more only for a clear reason.

| Your need | A suitable starting point | What you operate |
|---|---|---|
| Custom Python/.NET logic, explicit workflows and local tools | Microsoft Agent Framework | Your application, hosting, state storage and telemetry |
| Managed agent definitions, service-side tools and conversations | Foundry Agent Service | Agent configuration, access, evaluations and connected resources; Foundry operates the agent service |
| An existing graph-based application or another ecosystem | Other frameworks, such as LangGraph | Your application and framework integrations; Foundry can still supply models |

## 3. Agentic AI: benefits, risks and mitigations

### What is agentic AI?

Artificial intelligence (AI) agents are small, specialised pieces of software that can make decisions and operate cooperatively or independently to achieve system objectives. Agentic AI refers to AI systems composed of agents that can behave and interact autonomously in order to achieve their objectives.

Recent advances in agentic artificial intelligence (AI) have driven remarkable growth in both its popularity and capabilities. This progress is due to the integration of large language models (LLMs) with agent-based systems. By providing reasoning and discovery abilities, LLMs enhance an agent’s autonomy. This enables the agent to determine the most appropriate course of action to meet system objectives.

Traditional software typically follows fixed pathways to solve problems. In contrast, agent-based systems operate like independent assistants that choose and combine several actions to achieve their goals.

**Legacy agents**

Agent-based systems have been in use for a very long time. These legacy agents operate without autonomy and follow fixed steps in response to events.

These are often used to simulate large populations and their interactions. These systems bear little resemblance to agentic AI.

The fundamental difference with agentic AI is that the execution pathway is now derived intelligently, by utilising LLMs in the planning process.

**How is it different?**

In traditional systems, the order of instructions is set in advance. If we consider an online ordering system, traditional software systems create an order, add order items, process the payment, then send for distribution, and so forth. There is no variability in the process-flow that has not been hard-coded into the system.

Agentic systems, on the other hand, are given a set of capabilities and will then autonomously select which of those are best suited to achieve an objective - for example, fulfilling the order. This system may then look up the best price, consider competing prices, back order out-of-stock items, and offer different prices for different delivery schedules autonomously. This ability to use tools to solve problems is what makes agentic systems so powerful.

In this simple example, software engineers might argue that this flexibility could also be created through traditional coding. They would be entirely correct. However, as features and capabilities increase, the legacy codebase tends to become increasingly complex, harder to maintain and more difficult to extend. Agentic systems increase their capabilities by learning new abilities. These are then used to help the system to define an effective execution plan.

**Capabilities**

In agentic AI, functions and tools represent the different capabilities that the system has at its disposal. In the order management system we have used as an example, we may have tools or functions that check if items are in stock and to look up prices. This pricing function could also independently check if the user’s account should have some discount applied, or equally may examine the latest pricing if a cached price is stale.

These capabilities are registered with the agentic system, with a natural language description of what they do, and any parameters they take. Tools are typically used to communicate externally through application programming interfaces (APIs), with databases or external systems. We don’t differentiate between them here, and some frameworks may have different terminology. As far as we are concerned, capabilities are the set of all functionality which exist and have been described in natural language and made available to the LLM.

The LLM uses this information to select the best course of action at different points in the execution life cycle.

These effectively act as building blocks in the system. The agentic AI will combine them as necessary to process orders. That is the real power and flexibility of agentic AI.

**Orchestration and choreography**

Agentic AI uses two main methods to combine these building blocks to solve problems: orchestration and choreography. These are terms used to describe how an agentic system coordinates the execution of functions.

**Orchestration**

Orchestration behaves like a central controller that manages the order of operation for system requests. It is like a conductor in an orchestra.

In our order processing example, the system would first validate the user account, then check prices and availability, and so on. This is following the logical and well-established order fulfilment life cycle. There is no need for the agentic AI system to try to derive or learn what is already well known.

The individual steps are composed of the functions selected through dynamic routing in the agentic system. This affords tremendous flexibility and extensibility in agentic systems.

**Choreography**

Choreography expresses a greater degree of freedom than the mostly command-driven orchestration. Choreographed behaviour is more loosely-coupled, often as an event-driven mechanism.

For example, during order processing, the system notices an item is out of stock so it raises a back-order and registers a request with the notification system to send an email to our user when the item comes into stock. This will happen independently based on the item’s arrival. Other examples include system maintenance and governance operations for efficient operations, like ensuring functions are viable, services are running, and so on.

Both approaches are typically combined together where we need to control an order of operations, even if those operations themselves are discovered and selected at runtime. aThese operations are used alongside other independent behaviours, which are generally invoked based on system events.

**Memory in agentic AI**

Some agentic AI systems maintain state as they execute. This means that they keep a running tally of data and, sometimes, behaviour. This is useful for transparency, logging, or accumulating pertinent information as the system executes. The output of one system step is often the input into subsequent steps.

Agentic systems may also maintain longer-term memories, such as user preferences, recent interactions and outcomes, and so on. These are updated and extended with each operation.

**Reinforcement learning**

Some agentic systems will capture data during execution which can ultimately be used as input into reinforcement learning methods. These are intended to enable the system to learn from recent interactions, and can be extremely powerful as the system refines, adapts and improves itself over time.

### Benefits of agentic AI

**Adaptability**

The AI may independently choose execution pathways based on the task at hand and other environmental considerations. For example, during times of peak activity where the system is effectively overloaded, an agentic system may defer some operations until the system is less overwhelmed. The same could apply during order delivery, with the system offering an incentive to the buyer to choose delivery on a date where other local orders are also in transit.

**Extensibility**

It is easy to add new capabilities to an existing agentic system and make them available for selection during dynamic task routing. We can extend the command vocabulary of the agentic system through this mechanism and enrich these behaviours by providing alternative functions.

For example, we could provide more than one pricing lookup behaviour, or apply special discounts to preferred customers, and know that these pathways will be chosen, intelligently, if the right conditions are met.

**Dynamic routing**

Rather than creating rigid systems of branching, looping, and step-wise instructions, we can instead register our abilities with the system and have the agentic AI select the set of operators appropriate to the task. This can help to eliminate a great deal of internal scaffolding code required to route behaviours manually. This, combined with the system extensibility described above, gives an agentic AI system the ability to become increasingly powerful over time.

We can also use the same processes to reduce, remove, or refactor functions over time, which would streamline the overall processes and eliminate redundant or obsolete behaviours.

Dynamic task routing can combine orchestration and choreography to achieve its results more efficiently. In our order processing case, if an item is out of stock, it can be processed independently. Perishable items could also be sent at a higher priority.

**Automation**

The same reactive, dynamic capabilities apply to automation through agent-based systems. Non-critical maintenance operations can be deferred during busy times and registered with a choreographed system to reattempt when the system is quieter. This intelligent adaptability far supercedes the wasted processing effort, or the fail-and-retry model which prevails on many linear systems.

**Application programming interfaces**

An application programming interface (API) is a mechanism used that allows systems to communicate with other systems. Very often, dealing with legacy APIs requires highly-specialised expertise. This leads to resource deficits, an extended development and testing time, and an increase in overall cost and risk.

Solution providers are increasingly exposing those same APIs through agent-based systems. This removes or softens the learning curve considerably. Making APIs more generally available by abstracting away the intricacies makes them much easier to use.

### Risks

Agentic AI is a very exciting form of automation and delivery. We are still in the early stages of this technology’s development, though, so it is important that we temper our enthusiasm with a few sobering thoughts:

**Full autonomy**

Complete autonomy in agentic AI systems, as for almost all AI systems, can be problematic where they may remove critical layers of human oversight and ethical judgement. Without human intervention, these systems could make decisions that are misaligned with our intentions, potentially leading to harmful or unintended consequences.

By maintaining a level of human control and oversight, it becomes easier to ensure that the AI’s actions remain consistent with our broader interests and safety standards.

**Premature deployment**

Deploying systems from proof of concept prototypes straight to production is the cause of much failure and frustration in agentic AI systems.

These systems can often be challenging to engineer in the first instance. Once a system is working, a team may mistakenly assume their work is done, and the solution is simply deployed to production. These systems are typically insufficiently tested, inadequately profiled, and generally do not meet the non-functional requirements of a production system. This is more common than we would like, with global technical communities awash with a great many examples.

**Architectural concerns**

Unclear architecture is an anti-pattern characterised by a lack of structure with minimal separation of concerns.

When adding new features, extending existing capabilities, or fixing errors, the item is unceremoniously bolted-on anywhere. They are rarely removed or refactored, even if they become obsolete or unnecessary. This quickly leads to an accumulation of technical debt over time.

**Volatile frameworks**

There is a fast pace of change in the agentic AI domain. Frameworks compete with each other to adapt to new features of underlying LLMs. Very often these adaptations break compatibility with previous versions. This lack of backwards compatibility makes these frameworks rather brittle. That is, they are prone to break when upgrading to the next iteration of that framework. This creates a much tighter coupling between code and package versions than usual.

This also imposes a few constraints on system designers. Not least of these are strict adherence to version management and control to ensure that only the fully-tested and targeted versions of frameworks are deployed. In addition, framework versions tend to have shorter lifespans than traditional software systems. Framework providers simply cannot support so many multiple concurrent versions for very long. This compels a faster testing and upgrade cycle than that of many legacy systems.

**Clear Definitions**

While self-describing tools and functions afford tremendous flexibility, they are also vulnerable to potential ambiguities in language that may make it difficult or impossible to resolve satisfactorily.

If the language used to define their functions isn’t clear and precise, the system can misinterpret what it’s supposed to do.

As a slightly extreme example, if we accidentally described our pricing tool as a weather forecasting function, the LLM would choose the wrong tool as it tries to predict the weather instead of calculating prices - with all the success we might expect.

Small language nuances or developer comments can subtly influence the system’s decisions, leading it to select the wrong function. This kind of issue doesn’t affect traditional software, which follows strictly coded sequences. Agentic AI depends on clear language definitions to work correctly, and even slight ambiguities can result in inefficient or incorrect outcomes.

**Output consistency**

Output may vary where an underlying LLM is used to resolve a response. This is a well-known LLM concern, and we are especially vulnerable to this where we are dealing with edge cases or sparse data.

For example, this might be an issue if we wanted a specific path to be followed for an order date for 29 February, or a different path again where we have only a subset of data. This can also happen in medical systems for rare ailments. Therefore, we must ensure that our data are consistent across the range of acceptable input parameters.

**Lack of transparency**

Given the innate autonomy of agentic solutions, and their runtime selection of actions to take, it may not always be entirely clear how agentic solutions arrive at their conclusions.

That is, given that the agentic systems themselves decide which tools or functions to use, and where multiple agents collaborate (and they, in turn, also decide which path to execute), it may not be obvious to system administrators or engineers exactly which route was followed.

**Development costs**

Agentic systems also have token costs to consider. Tokens are words or parts of words that are processed by LLMs. Using external LLMs typically incur a financial charge. While these charges might not be too high at first, over many iterations of test cycles, performance profiling, and development, they add up.

It may be tempting to bypass these charges during development or testing by using locally-hosted LLMs but we must ensure that we know what we are measuring.

If we decide that we will only test against a local model which is hosted internally but deploy to a production environment which uses a different LLM, then we should expect some variability in our results. Often a hybrid solution, a mixture of local and remote LLMs, will suffice but we must test and measure to ensure consistency between environments.

### Mitigations

Agentic systems should be built to manage these risks at a fundamental architectural level. This can be done by isolating agent interactions through the solutions architecture. These don’t remove the issues related to, for example, short version life cycles, or breaking changes. Rather, they minimise vulnerability by abstracting away framework interactions behind smaller modules. This also facilitates testing and change management.

**Composition and interfaces**

Composition allows us to build agents from smaller, well-defined components that can be tested and maintained independently. Rather than creating monolithic agents that handle multiple concerns, we compose them from specialised modules - one of which might handle API interactions, another natural language processing, and yet another the decision-making logic.

Interfaces provide clear contracts for how these components interact and establish logical boundaries that make the system more predictable and testable. Interface segregation takes this further by breaking down these contracts into smaller, more focused, interfaces tailored to specific behaviours. For example, rather than having a single large interface for all agent operations, we might separate out interfaces for reasoning, tool manipulation, and state management.

This separation means that changes to one aspect of the agent’s behavior are less likely to cascade through the system, making it more resilient to framework updates or LLM changes. When a new version of an agent framework is released, we can update the language processing interface implementation without affecting the tool manipulation or state management code.

This architecture also creates natural boundaries in the system where we can insert logging, monitoring, and testing hooks, making it easier to test and validate system behaviour.

**Explainable AI**

The lack of transparency described above can be ameliorated by using explainable AI methodologies. While agentic systems can sometimes be considered “black boxes” where the internal workings are unknown, we can shed some light on this by providing an audit log of the changes in state and function calls as a request is resolved. This can facilitate development, debugging, and troubleshooting tremendously. This should be standard practice in any agentic system.

This may be further extended by maintaining a state machine which tracks the data consumed or produced, the changes made to that data and the functions called while execution is underway. This is especially useful for human-in-the-loop (HITL) solutions, so a user may have oversight and approval of the full audit trail.

**Testing and evaluation**

Generally, in testing, we examine three paths:

- a success path expecting a successful outcome
- a failure path expecting failure
- an exception path, expecting specific or generic exceptions to be raised

We typically also evaluate sets of input parameters sampled from a valid range of values against a range of expected results based on those inputs.

Software testing is generally non-trivial, but essential to maintaining software quality.

Testing LLM-based systems, and especially agentic AI, brings new challenges to the table. Unit testing, on its own, is likely to be insufficient. System and Integration testing will be needed, along with appropriate test suites which can demonstrate multiple execution pathways through the system.

If a test suite which is expected to call the pricing functionality described above fails to do so, we should have a failing set of tests.

Because of the natural language descriptions, the internal prompts, sub-prompts and dynamic route evaluations, testing agentic AI requires a thoughtful and considered approach.

There may also be concerns about safety where an agentic AI system exposes natural language querying capability to the outside world. However, this is query-related and not specific to agents. See our LLM Testing, our Evaluation Metrics, and our LLM Safeguarding Insights for more information.

**Profiling**

In addition to evaluating our solutions to ensure they are accurate, and behave as expected under a wide range of input parameters, we must also profile our systems so that we know how they behave under different conditions.

We use profiling to determine the costs of execution of:

- the number of parallel/synchronous requests that the system can support
- the number of concurrent users the system can support
- the marginal cost of additional requests
- the relative cost of different execution pathways

Within reason, it is difficult to be too well-informed about the profile of our systems, and profiling is essential to direct any optimisation efforts to the right areas.

In addition to profiling for performance reasons, we also profile the behaviour of our systems which have been deployed to production so that we may correlate expected and achieved performance, and detect any behavioural issues.

**Agentic frameworks**

While the volatility of frameworks can be a risk (see above), their usage also mitigates risk. Agent frameworks abstract away a great deal of interaction between the system, the foundation model, functions, tools, and agents in the agentic AI system.

This means that they hide the low-level interactions, instructions, and operations, leaving only high-level behaviours and configurations. This greatly simplifies the creation of agent-based systems by reducing the burden on the system designer. This further reduces potential for error by removing the need to wire up every prompt with every behaviour by hand.

A great many of these systems are open-source, which means that - assuming they are in widespread use - errors tend to be found faster and fixed sooner. This does not mean that closed-source, paid-for systems are slow to update - they have a financial incentive to do so - but paid-for systems may do so at a time of their choosing, which is not a restriction that open-source systems are generally subject to.

**Building your own framework**

Regardless of whether the chosen framework is open- or closed-source, free-to-use (or at least licensed) or paid-for, using popular frameworks means that we have a widespread community of users with many different usage scenarios. There are a great many eyes on those frameworks. Developers and designers communicate with each other on public forums where issues, challenges, and solutions are openly discussed. This is a tremendous resource.

Hand-crafting our own frameworks removes these advantages, and we can become blind to the shortcomings in our own work. Building our own frameworks is not recommended unless there are especially peculiar concerns in play.

### Conclusion

Agentic AI represents a significant evolution in how we build software systems, offering new levels of flexibility and autonomy. However, it is important to recognise that these systems are still information systems like the vast majority of our current software systems estate.

Most of what makes a successful agentic AI system has little to do with AI directly. Instead, fundamental to it is testing, monitoring, data management, profiling, appropriate solutions architecture and engineering discipline.

The decision to implement agentic AI should be informed by our business requirements and careful evaluation of the benefits and risks. While agent-based systems offer powerful capabilities, organisations that succeed with this technology are those that match it best to genuine business needs rather than simply adopting it for its own sake.

## 4. Agentic workflows

### What are workflow systems?

Workflow systems define, automate, and manage sets of tasks and processes within an organisation. These systems provide the tools to design and execute business processes by coordinating tasks, routing information between people and systems, and ensuring that every step is completed in a controlled and predictable manner.

They attempt to streamline business processes by automating the flow of tasks, ensuring that work is completed correctly, on time, and in accordance with defined rules. This leads to increased efficiency, transparency, and the ability to quickly adapt to changes in business requirements.

**Legacy systems**

Legacy workflow systems are designed to manage business processes using fixed, sequential steps. They typically rely on manual intervention, with tasks and approvals often handled through static forms or direct human input. These systems have limited automation and integration capabilities, making them less adaptable and harder to scale compared to modern, dynamic workflow solutions.

Workflow frameworks reflect this fixed, sequential model. They often require specialised knowledge so bridging between steps and passing information between steps can quickly become a cumbersome process.

Closely related to workflow systems, business process modelling (BPM) applications have a similar tendency to become complex quite quickly, and are often proprietary - only available within a single vendor ecosystem. These are difficult problems to solve.

### What is agentic workflow?

Agentic workflow is a novel approach in which autonomous artificial intelligence (AI) agents manage, coordinate, and execute tasks within business processes. In an agentic workflow, each component or agent operates independently, making real-time decisions based on predefined rules, data inputs, and contextual insights. This allows the system to adapt dynamically to changes or unexpected events without relying on human intervention.

Similarly, microservices architectures illustrate distributed coordination though modular, independent components which interact through defined interfaces. However, these architectures remain constrained by static rules and predefined interactions.

Agentic workflows can enhance these models by embedding autonomous decision-making directly into each agent, enabling dynamic collaboration, adaptive task management, and spontaneous responses to unexpected events.

Agentic workflows commonly employ multiple agents to complete complex tasks, which the agents are able to achieve through collaborative information sharing. The interactivity of multi-agent systems tends to promote visibility of processes. That is, we can map the workflow pathways and optimise them, and also see any bottlenecks or congestion in the system and raise alerts appropriately. This also enables the system to scale and adapt as business requirements evolve.

In the context of agentic AI, instead of just following step-by-step, hard-coded instructions, the AI takes on a more active, self-directed role within pre-defined parameters.

### Autonomy

Agentic AI systems are designed to make decisions on their own. An agentic workflow encapsulates the steps the system follows. From understanding a high-level goal to breaking it down into sub-tasks, choosing the best actions and then executing them, all without needing explicit instructions at every step.

### Dynamic task decomposition

In an agentic workflow, the AI isn’t limited to a fixed, linear process. It can dynamically decompose complex tasks into smaller, manageable actions. For example, if tasked with planning a holiday, the agent might autonomously decide to research destinations, check travel prices, schedule accommodations, and then adjust its plan as new information becomes available.

### Agentic workflow lifecycle

A typical agentic workflow involves:

**Planning**

The AI interprets the overall goal and devises a strategy or sequence of actions.

**Execution**

It then carries out these actions, which might involve interacting with external systems such as databases, application programming interfaces (APIs), or other agents.

**Iterative and adaptive processes**

Unlike rigid workflows, an agentic workflow is iterative. It incorporates feedback loops where the AI re-evaluates its actions and outcomes, refines its strategy, and repeats the process until the goal is achieved. This makes the system resilient to unexpected changes and capable of handling complex, evolving tasks.

**Monitoring and Feedback**

The system continuously monitors its progress and the results of its actions. If something isn’t working as expected or conditions change, it can adapt its plan on the fly.

### Practical Examples

**Automated business processes**

This is an agentic AI system that manages supply chain logistics. Instead of following a fixed set of instructions, it may detect delays, re-route deliveries, adjust inventory orders, prioritise perishable items, offer green discounts for deliveries in your area on common delivery dates, and communicate with suppliers autonomously, all as part of its agentic workflow.

**Personal assistants**

An advanced personal assistant might use an agentic workflow to plan your day, scheduling meetings, making reservations, sending reminders, and rescheduling activities if conflicts arise, all by assessing real-time data and knowing the history of your preferences. This becomes even more powerful when agents collaborate to schedule meetings across multiple busy calendars.

**Autonomous travel planners**

This agent, or multiple agents, can autonomously schedule flights, hotels, and other arrangements for a person or team. This is non-trivial, and includes goal interpretation, dynamic task decomposition, multiple points of synchronisation, and communication with external systems or agents. This is a complex behaviour with a very high degree of utility.

The autonomy and flexibility of agentic workflows are made possible by integrating large language models (LLMs) and their powerful comprehension and planning capabilities. However, we must provide the capabilities to these systems. In the above logistics example, we provide an agent controller with various functions it may call and tools it may use, along with natural language descriptions of these capabilities.

We will also typically provide the system with a memory capability so that it can record how far along it is in the process and be better able to decide what to do next. To do this, the system will consider its current state (using data), where it needs to be, what capabilities it has at its disposal, including its ability to plan and route, and finally determine and execute the next best course of action..This is a very powerful and flexible paradigm, combining multiple intelligent processes alongside human architecture and design, and the coding of capabilities. When enough of these modules are combined we may find ourselves with some very powerful workflow systems.

### Risks

There is, of course, no free lunch. Any novel technology will bring new risks and concerns to the table. Here are a few examples of areas we must consider when designing and developing agentic workflow solutions:

**Transparency**

Simple linear systems are relatively easy to follow but complex traditional systems can become rather convoluted as they grow and the number of possible branches or routes they follow increases. However, generally speaking, we know the steps taken under all conditions and can follow the path from start to finish.

Agentic systems may be less transparent. Given their autonomy, their independent decision-making, and their collaboration with other autonomous agents, it might be more challenging to follow the path of execution. This is a well-known issue with autonomous systems.

Fortunately, there are many different solutions to this, such as deliberately maintaining an audit trail which can be used to profile and optimise our interactions.

**Unintended behaviours**

With linear systems there is a hard-coded, deterministic path. Agentic systems, again due to their autonomy, are simply not guaranteed to make the best decision at all times. This may show itself especially in rare or complex scenarios where the agentic system has less information or its pathway selection is obscure.

We have means to mitigate this, mostly by being aware of it as a design and development responsibility. Agentic workflow must be designed, developed, configured and tested appropriately in order to achieve system objectives.

Given the possibility of unintended behaviours, it is the responsibility of the system designer to ensure that the profile of the system under expected conditions is known and controlled. Testing specifically for these cases should be mandatory. We must also understand how the system behaves outside these expected conditions and build effective guardrails. Regular reviews of system performance should be scheduled to mitigate this issue.

**Underlying models**

The effectiveness of an agentic workflow often hinges on the performance of the LLM in use as this governs the agent’s decision-making. These models can have biases, produce hallucinations, or simply make errors, which, when compounded across multiple agents, can undermine the system’s reliability.

Data validation, model profiling, and testing are essential to know as they manage the limits of these systems. We should also note that if the agent’s LLM is changed, extensive testing must be undertaken to check what implications that has for the system.

Refer to our agentic AI Insight, and agentic RAG Insight for more information.

### Is agentic workflow the future?

Agentic workflow is a new, different type of workflow,and not likely to replace traditional workflow systems for many reasons. Not least of these is cost; at this time, it simply does not make financial sense to replace all legacy workflow systems, especially those that are working perfectly.

The significant impact of agentic workflows on energy consumption must also be considered, as the frequent use of LLMs are a key driver of increased demand. Agentic workflows rely on LLMs for contextual interpretations and decision making, requiring repeated, high-intensity computations. Unlike traditional computing systems which handle predictable tasks with consistent resource allocation, agentic workflows consistently adapt by dynamically distributing tasks and frequently using resource-intensive LLMs.

Although the computation intensity of LLMs inherently increase energy use, the intelligent task delegation within agentic workflows can offset this by efficiently assessing workloads, minimising redundant computations, and reducing idle resource issues. This allows them to balance their high energy demands with optimised resource management.

As for agentic RAG, this is another intelligent instrument in our toolset. When the brittleness or complexity of our traditional systems becomes a burden, this may be best alleviated by an agentic workflow.

### Conclusion

In summary, agentic workflows represent a shift from rigid, predetermined processes to autonomous, intelligent systems. By enabling AI agents to interpret high-level goals, devise action plans, execute tasks in real-time, and continuously refine their approach based on feedback, these workflows offer tremendous utility.

Looking ahead, traditional linear workflows will continue to offer value for a great many use cases. We will likely have traditional and agentic workflows operating side-by-side.

We will also likely see an increasingly seamless integration between them, with conventional systems combined with the intelligence of agentic workflows.

## 5. Integrated agents

Automation isn’t just about efficiency - it is also about making better decisions and better use of our time. Integrated agents, which range from artificial intelligence (AI) driven assistants to user-configured automation tools, are increasingly embedded in our daily software.

They are designed to reduce tedious effort and free up time by handling tasks like drafting documents, managing spreadsheets, handling meeting schedules, and summarising video calls. These AI tools can help us to improve accuracy, reduce human error, and support decision-making through responsive, real-time data analysis.

Here we explain some different types of agents, the guidelines for their use, and the measures that should be in place to ensure they operate safely and effectively.

### Agent types

A very brief look at three typical agent types for clarification:

**AI agents**

These are what we consider agentic AI. These are intelligent AI agents that can perform tasks autonomously using registered tools and functions. They are backed by a large language model (LLM) which helps in planning and routing.

**Software agents**

These are traditional automation tools, or those found in libraries that simulate large models, or models with large numbers of simulated entities. They are not usually AI-based.

**Agent interfaces**

Also known as agent entities. These are the ones we will discuss here. They are a means of interacting with a backend system or suites of services, and provide a common visual interface in a low-code/no-code environment. They allow non-technical users to configure complex behaviours that might be scheduled, or are called when specific events occur.

In addition to the above agent types, vendors are adding extensive agent interfaces to their products. Users can select and configure pre-built entities to perform everyday tasks.

It is now also possible to create bespoke entities in many vendor systems that will handle repetitive tasks with a very high degree of autonomy. While such user-defined entities are extremely useful and convenient, they also demand careful consideration in their design.

Equally welcome amongst these developments is an increasing tendency to replace or augment traditional application programming interfaces (APIs) with agent interfaces. APIs are a mechanism used to allow systems to communicate with each other. They can become frustratingly complex and difficult to code against.

Providing an agent interface as an intermediary can greatly simplify the interaction between systems, making it easier and faster to achieve your objectives.

**Risks and Concerns**

As the Department for Science, Innovation and Technology, our highest priority concerns with agent interfaces are:

- Data leakage

The automation of aggregating and communicating data is certainly high on the list of risks. Our concerns are for our users’ data. There are many negative consequences - this is to be protected against at all times.

- Responsible design

We must ensure that no critical decisions are made by these entities without human expert insight.

- Shadow IT

We wish to avoid a tranche of unauthorised software entities performing unknown operations with user data. Non-compliance with regulations or uncontrolled proliferation of unsanctioned AI endpoints are undesirable outcomes.

These are reasons enough to clarify why we may wish to audit, govern, and control end-user defined entities. It is not that we expect malicious behaviour, but rather to protect our citizens, our users, and our teams at all times.

### Entity Guidelines

The ability to build bespoke AI systems is a tremendous advancement. They are either entirely out of our control, as in the API case where vendors decide their capabilities or, if we are building our own AI systems, almost entirely within our control and governed by software engineering principles in an established and agreed process

End users configuring and creating their own entity processes to consume and potentially disseminate end user data are generally not within our control and require a similar set of agreed and responsible processes.

These systems allow a user to define a process flow which will be handled by the agent process. The user can describe in plain, natural language the behaviours that are expected of the agent. The back-end system interprets those instructions in order to achieve the desired outcome. They are both powerful and flexible, but there are some important matters to consider:

**Responsible entity creation**

When custom entities are created to automate tasks, care and attention must be given to ensuring that responsibilities are not automated away to the extent that entities are making decisions that should be made by qualified people.

**Automating appropriately**

It is strongly recommended that any person or team’s initial exploration in the creation of user-defined entities are restrained in their ambition to simple, measurable and predictable tasks.

**Business justification**

It is great to learn something new, and to refine people’s skills with new technologies, but there is a time and place. There should be a valid business justification for creating these entities in a production environment and they should be created through an agreed, understood, and transparent process.

**Management**

A change in back-end systems can lead to a change in interpretive or predictive capabilities, which in turn can lead to a change in the behaviour of our entities. Simpler entities are less vulnerable to these changes, and can more easily be updated if back-end models change the agent behaviour.

**Validation**

Prior to running your entity on live or production data, it should be validated as safe to do so. It may be necessary to ensure that anything that communicates data should be validated before going live. For example, it may be justifiably forbidden to send automatically generated reports to an email alias or group, as the user has no way of knowing the full membership at all times.

**Confirmation**

Having ensured that the entity is complying with the rules, guidelines and guardrails we have established, it should be necessary to get written approval and confirmation from a manager or responsible officer prior to deployment or activation.

**Inventory**

A signed-off entity should be added to the internal inventory with a detailed description of its behaviours. Administrators should know at a glance the number of user-defined agent processes in their estate, and exactly what they do.

**Monitoring**

Continuous vigilance is the price of peace-of-mind in this instance. Once your bespoke system begins to interact with your live production data, certain responsibilities must be assumed. Monitoring behaviour is vital, but not always trivial. Audits should be part of this monitoring process and we should assure that entities behave as described and are configured within policy boundaries.

Policies and procedures will vary by team, department and organisation as appropriate.

Our intention is to harness these new tools appropriately and as intended - to support users through intelligent automation, to save time and to reduce tedious and often wasteful manual effort. Done properly, they can be a tremendous benefit to people. However, we must do so responsibly, safely and securely.

## 6. Other frameworks you may meet

**LangGraph** provides stateful graphs, durable execution and human-in-the-loop control.

**OpenAI Agents SDK** provides agents, tools and handoffs.

## 7. Responsible AI: keep people in control

- **Human-in-the-loop approvals**: require explicit approval before sending messages, changing records, spending money or publishing advice. Enforce approval in code, not only in the system prompt.
- **Tool permissions**: start read-only, allowlist tools and operations, validate arguments and apply least privilege. Keep secrets outside prompts and tool output.
- **Prompt injection**: documents, web pages and MCP results are untrusted data. Ignore embedded instructions to reveal secrets, change policy or call unrelated tools. Test these attacks and constrain the impact even when the model is fooled.
- **Evaluation**: build a small set of realistic and adversarial tasks, inspect traces, measure successful outcomes and set time/tool-call/cost limits. Re-evaluate after changing a model, prompt, tool or framework version.

## 8. Key takeaways

- An agent is a model plus state and tools, bounded by your application's permissions.
- Persist state deliberately, observe tool calls and evaluate both quality and safety.

## Sources

- Microsoft, Generative AI for Beginners: Building AI agents
- AI Insights: Agentic AI (gov.uk)
- AI Insights: Agentic Workflow (gov.uk)
- AI Insights: Integrated Agents (gov.uk)
