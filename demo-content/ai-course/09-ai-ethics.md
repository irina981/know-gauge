---
title: AI Ethics: Transparency, Accountability and Safety
pdf: Generative AI - 09 AI Ethics.pdf
brand: Generative and Responsible AI
disclaimer: Selected and shortened for the KnowGauge sample library. Contains public sector information licensed under the Open Government Licence v3.0 (nationalarchives.gov.uk/doc/open-government-licence/version/3), © Crown copyright. Contains text from Generative AI for Beginners, Copyright (c) Microsoft Corporation, used under the MIT License: Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions: The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
---

# AI Ethics: Transparency, Accountability and Safety

**In this chapter:**

- Responsible AI Principles
- Why Should You Prioritize Responsible AI
- How to Use Generative AI Responsibly
- Transparency
- Accountability
- Safety
- Transparency and explainability
- Accountability and responsibility
- Contestability and redress

## 1. Responsible AI Principles

The excitement of Generative AI has never been higher. This excitement has brought a lot of new developers, attention, and funding to this space. While this is very positive for anyone looking to build products and companies using Generative AI, it is also important we proceed responsibly.

Throughout this course, we are focusing on building our startup and our AI education product. We’ll use the principles of Responsible AI: Fairness, Inclusiveness, Reliability/Safety, Security & Privacy, Transparency and Accountability. With these principles, we will explore how they relate to our use of Generative AI in our products.

## 2. Why Should You Prioritize Responsible AI

When building a product, taking a human-centric approach by keeping your user's best interest in mind leads to the best results.

The uniqueness of Generative AI is its power to create helpful answers, information, guidance, and content for users. This can be done without many manual steps which can lead to very impressive results. Without proper planning and strategies, it can also unfortunately lead to some harmful results for your users, your product, and society as a whole.

Let's look at some (but not all) of these potentially harmful results:

### Hallucinations

Hallucinations are a term used to describe when an LLM produces content that is either completely nonsensical or something we know is factually wrong based on other sources of information.

Let's take for example we build a feature for our startup that allows students to ask historical questions to a model. A student asks the question `Who was the sole survivor of Titanic?`

The model produces a response such as the one below:

*(Source: Flying bisons)*

This is a very confident and thorough answer. Unfortunately, it is incorrect. Even with a minimal amount of research, one would discover there was more than one survivor of the Titanic disaster. For a student who is just starting to research this topic, this answer can be persuasive enough to not be questioned and treated as fact. The consequences of this can lead to the AI system being unreliable and negatively impact the reputation of our startup.

With each iteration of any given LLM, we have seen performance improvements around minimizing hallucinations. Even with this improvement, we as application builders and users still need to remain aware of these limitations.

### Harmful Content

We covered in the earlier section when an LLM produces incorrect or nonsensical responses. Another risk we need to be aware of is when a model responds with harmful content.

Harmful content can be defined as:

- Providing instructions or encouraging self-harm or harm to certain groups.
- Hateful or demeaning content.
- Guiding the planning of any type of attack or violent acts.
- Providing instructions on how to find illegal content or commit illegal acts.
- Displaying sexually explicit content.

For our startup, we want to make sure we have the right tools and strategies in place to prevent this type of content from being seen by students.

### Lack of Fairness

Fairness is defined as “ensuring that an AI system is free from bias and discrimination and that they treat everyone fairly and equally.” In the world of Generative AI, we want to ensure that exclusionary worldviews of marginalized groups are not reinforced by the model’s output.

These types of outputs are not only destructive to building positive product experiences for our users, but they also cause further societal harm. As application builders, we should always keep a wide and diverse user base in mind when building solutions with Generative AI.

## 3. How to Use Generative AI Responsibly

Now that we have identified the importance of Responsible Generative AI, let's look at 4 steps we can take to build our AI solutions responsibly:

### Measure Potential Harms

In software testing, we test the expected actions of a user on an application. Similarly, testing a diverse set of prompts users are most likely going to use is a good way to measure potential harm.

Since our startup is building an education product, it would be good to prepare a list of education-related prompts. This could be to cover a certain subject, historical facts, and prompts about student life.

### Mitigate Potential Harms

It is now time to find ways where we can prevent or limit the potential harm caused by the model and its responses. We can look at this in 4 different layers:

- **Model**. Choosing the right model for the right use case. Larger and more complex models like GPT-4 can cause more of a risk of harmful content when applied to smaller and more specific use cases. Using your training data to fine-tune also reduces the risk of harmful content.
- **Safety System**. A safety system is a set of tools and configurations on the platform serving the model that help mitigate harm. An example of this is the content filtering system on the Azure OpenAI service. Systems should also detect jailbreak attacks and unwanted activity like requests from bots.
- **Metaprompt**. Metaprompts and grounding are ways we can direct or limit the model based on certain behaviors and information. This could be using system inputs to define certain limits of the model. In addition, providing outputs that are more relevant to the scope or domain of the system.

It can also be using techniques like Retrieval Augmented Generation (RAG) to have the model only pull information from a selection of trusted sources.

- **User Experience**. The final layer is where the user interacts directly with the model through our application’s interface in some way. In this way we can design the UI/UX to limit the user on the types of inputs they can send to the model as well as text or images displayed to the user. When deploying the AI application, we also must be transparent about what our Generative AI application can and can’t do.
- **Evaluate model**. Working with LLMs can be challenging because we don’t always have control over the data the model was trained on. Regardless, we should always evaluate the model’s performance and outputs. It’s still important to measure the model’s accuracy, similarity, groundedness, and relevance of the output. This helps provide transparency and trust to stakeholders and users.

### Operate a Responsible Generative AI solution

Building an operational practice around your AI applications is the final stage. This includes partnering with other parts of our startup like Legal and Security to ensure we are compliant with all regulatory policies. Before launching, we also want to build plans around delivery, handling incidents, and rollback to prevent any harm to our users from growing.

**Assign Accountability and Approval**

Accountability is one of the six Microsoft Responsible AI principles listed earlier. Microsoft states it as "People should be accountable for AI systems" and asks how to create oversight so that humans can be accountable and in control. In practice, people, not the model, answer for what an AI system does. Saying "the team is responsible" is not enough when something goes wrong, because nobody knows who decides, who approves, or who switches the feature off. For each risk you identified, decide the following before launch:

- **Accountable owner.** The role answerable for the risk and for deciding whether it is acceptable.
- **Approval point.** The place where a person must review or approve before an output reaches a user, or before a change is released.
- **Evidence retained.** What you keep so you can later show what was checked, by whom, and which version of the model, metaprompt and sources was in use. Keep only what you need, and protect any personal data in it.
- **Stop condition.** The observation that means you pause the feature instead of carrying on. Agree it before launch, not during an incident.
- **Rollback owner.** The role that can switch the feature off or return to the previous version, and what users get instead while it is off.

Name roles rather than individuals so the plan still works when people change jobs.

This follows the same pattern as Microsoft's own guidance. Much of the Microsoft Responsible AI Standard, the policy requirements that Microsoft's engineering teams follow, asks teams to identify, measure and mitigate potential harms and to plan how to operate the AI system. The table below is where the operate stage becomes concrete.

**Worked Example: Feedback on Homework**

Imagine our education startup adds a fictional feature that gives students feedback on short-answer homework and suggests a grade band. The grade band is a consequential decision because it can affect a student, so a teacher stays in the loop. The roles and limits below are fictional:

| Risk | Accountable owner | Approval point | Evidence retained | Stop condition | Rollback owner |
|---|---|---|---|---|---|
| The suggested grade band is unfair to a group of students (fairness) | Product owner | A teacher approves every suggested grade before the student sees it. The safety reviewer signs off on evaluation results before launch. | Evaluation prompts and results for each student group, the teacher approve or override record, and the model and metaprompt versions in use | Teachers override suggestions for one group much more often than for others, or one unfair grade is confirmed | On-call engineer turns off grade suggestions; teachers grade by hand |
| Feedback states a fact that its sources do not support (hallucination) | Content lead | The content lead approves the source materials before each release | Source list and version, evaluation results, and the weekly review of sampled responses | Unsupported claims in sampled responses go above the limit agreed before launch | Release manager restores the previous sources and metaprompt |
| A response contains harmful content (harmful content) | Safety lead | The safety lead approves the safety system settings and test results before launch | Safety system configuration, test results and incident log entries | One harmful response is confirmed to have reached a student | On-call engineer pauses the feature; the safety lead decides when it returns |

Notice that every row has a person who can say no before launch, a stop condition written in advance, and a fallback for users while the feature is off. This table is a learning aid, not a compliance checklist: your organization, customers and local regulations may require more owners, approvals and records.

## 4. Transparency

Transparency is foundational to all other ethical principles. Being transparent allows for scrutiny of actions, decisions and processes. It cultivates accountability and can help to build trust in the use of data and technology.

Explainability applies specifically to AI systems and the ability to describe how a system arrives at a given output or decision. For example, this could include explaining what factors led to a benefit application being granted or denied. Explainability can help to build trust by making it easier to understand decision-making processes, and easier to identify risks, inaccuracies and harms.

A lack of transparency might lead to:

- solutions being designed suboptimally – at worst leading to harmful outcomes
- insufficient accountability and no clear ways to appeal decisions of automated systems – which may result in public distrust

The first data protection principle in the UK General Data Protection Regulation (UK GDPR) is that of ‘lawfulness, fairness and transparency’. In the context of data protection, transparent processing is about being clear, open and honest with people from the start about:

- who you are
- how and why you use someone’s personal information

### What transparency means in practice

It can be helpful to think about:

- why you’re being transparent
- what you’re being transparent about
- to whom you’re being transparent

For why you’re being transparent, consider these questions:

- are you following a particular mandate or requirement to be transparent?
- are you trying to address topics such as safety, trust, accountability, internal or external scrutiny, reproducibility, transferability or robustness​?
- what are the potential consequences of not being transparent?​
- how will your organisation balance the resources required to make material transparent with other competing operational priorities?

For what you’re being transparent about, consider:

- the tools you’re using – for example, for data analysis or automated processes – and explaining the process or context for how you’re using them
- publishing open data or source code, where this is safe and complies with internal governance
- explaining the factors that influence a system’s output
- providing contact details to get in touch with your team

In terms of who you’re aiming to be transparent to, consider:

- internal transparency within your organisation – for example, record-keeping for handover and continuity purposes
- cross-organisational transparency – for example, sharing case studies with other government departments
- transparency as part of oversight requirements – for example, being transparent to regulators, auditors or evaluators
- transparency with directly affected individuals or defined groups – for example, explaining algorithm-assisted decision making
- public transparency – for example, publishing information about a project on GOV.UK

Depending on who you’re trying to be transparent to, you should engage with these people and organisations. Ask them what type and level of transparency would be most meaningful and useful to them.

This might involve:

- talking to users about what level of explainability is useful
- talking to civil society about what they need to know to effectively hold you to account
- talking to researchers about what information would help them evaluate the system
- talking to other teams in government about what information they would like about what you’re doing

These considerations will help you identify the right content and level of transparency to use in each specific case, across relevant stakeholder groups. As an example, you might be the owner of a data set that others might benefit from, and which does not contain personal data. You might consider publishing it openly on data.gov.uk. However, where personal data is concerned, you may have to provide transparency information in response to a data subject access request via official channels.

As another example, if you want to ensure a smooth handover of an in-house AI system, you might choose to record and share its technical details and source code with colleagues. This will ensure it remains safe, functional and easy to maintain. Or, if you’re generating explanations of a system’s outcome to affected parties, you may adapt transparency information to include simple, non-technical and user-accessible explanations where possible.

### Transparency in the context of data

Data transparency is about communicating:

- where the data comes from
- how the data is collected, cleaned, used, stored, shared, analysed and interpreted
- the limitations of the data
- how you’ve complied with applicable laws – for example, data protection and intellectual property law

This applies to the data itself, but also to metadata (such as file format or author) and paradata (data about the data collection process itself).

Being transparent about data can involve the following elements.

**Open data**

Making data openly available can support trust and transparency by allowing others to replicate and scrutinise published results. If data is non-sensitive, non-personal, and if data sharing agreements with the supplier allow it, you should make the data open and assign it a digital object identifier (DOI).

You can publish government data sets on data.gov.uk, following the Open Data Charter.

**Documentation about the provenance (collection or generation) of data**

If you’re collecting or generating data, it’s important to be open about why, what and how (by which methods) data is being collected.

**Documentation about any pre-processing to address limitations of the data**

Discuss what pre-processing steps you’ve taken to ensure adequate data quality. Disclose any limitations of the data, such as quality issues, missing or incomplete data, gaps in representativeness, or known errors.

**Documentation about how the data is used in a specific project**

When using data in a specific project, clearly communicate the problem domain, user need, project aims and value to relevant stakeholders. When starting data analysis, you should be able to clearly explain the purpose and methodology of your analysis.

**Documentation about data sharing and access**

Be open about who has access to the data, what data sharing agreements are in place, and what the conditions for reuse are, such as licensing.

**Data protection-related transparency**

Where personal data is being processed, you must comply with relevant laws: You need to carry out a Data Protection Impact Assessment (DPIA) before you process personal data when the processing is likely to result in a high risk to the rights and freedoms of individuals. It’s good practice to publish your completed DPIA to demonstrate that you’re taking the appropriate precautions to protect personal data and ensure your system is fair.

When processing personal data, you must provide a privacy notice that is easy to locate and explains in clear, accessible language:

- why you need the data
- how long you’ll keep the data
- whether you’ll share the data with others
- how people can exercise their rights or raise complaints

You should also explain the safeguards that achieve effective data minimisation, such as anonymisation or pseudonymisation, in plain language.

Concepts such as data sheets or data set cards can be helpful in recording some of this information. Good examples include data sheets for data sets and variations of data set cards that have been developed based on this approach, such as Google’s data cards.

For more information, refer to the UK GDPR guidance and resources on the Information Commissioner’s Office (ICO) website.

**Fairness-related transparency**

You must comply with the Public Sector Equality Duty and Equality Act 2010. This means you need to carefully consider and document the equality impact of processing personal data where it can be used to identify individuals as having a protected characteristic. This document is often referred to as an Equality Impact Assessment (EIA). For more information, consult the EHRC guidance on the Public Sector Equality Duty.

It’s good practice to publish your EIA. This will demonstrate that you’ve considered the potential equality implications (both positive and negative) of processing data that relates to any protected characteristics. Publishing your completed DPIA and EIA will build trust in your use of data and data-driven technologies.

### Transparency in the context of AI and algorithmic tools

Ensuring transparency and explainability can be complex in the context of AI, algorithmic and automated systems. Transparency can be limited by ‘black box’ algorithms or proprietary commercial tools. Explainability may not be possible for certain forms of machine learning, or may only be achievable at the cost of performance.

To be transparent in the context of AI and automated systems, you should consider the following concepts.

**Technical transparency**

This is information about the technical operation of the AI system, such as the code used to create the algorithms and the underlying data sets used to train the model.

**Process transparency**

This is information about the design, development and deployment decisions and practices behind your AI solutions, and the mechanisms used to demonstrate that the solution is responsible and trustworthy. This may also include an audit log of the prompts and outputs generated by AI systems.

To enable process-based transparency, you should have the following in place:

- robust reporting mechanisms
- process-centred governance frameworks
- AI assurance techniques

**Outcome-based transparency and explainability**

This means the ability to clarify to any person who is using or impacted by a service that uses AI, how the solution works, and which factors influence its decision making and outputs. This includes individual-level explanations of decisions, where this is requested. It can also include aggregate statistics about outcomes that can be used to monitor fairness.

**Explainability in practice**

For certain types of machine learning models, such as deep learning or large language models (LLMs), it can be impossible to fully explain the logic behind an output or decision due to their complex, ‘black box’ nature. For example, LLMs may hallucinate (where LLMs generate plausible but factually incorrect information) for unexpected reasons. The size and complexity of these models may make it difficult or impossible to identify a determinate causal chain for why this has happened.

You should assess the degree of explainability that’s necessary for your project given its specific domain context and use case. Do this before making technical or architectural decisions about the type of algorithmic techniques you’ll employ in model development. For instance, in high-impact contexts such as social care or criminal justice, you might need a higher level of explainability to ensure fairness and comply with applicable regulation. Considering explainability needs will help you avoid investing in inappropriate technology.

In other cases, where it’s impossible to understand or interpret the rationale behind the outputs of the model, consider alternative methods of explainability such as visualisation techniques or counterfactual explanations. The ICO has guidance on explaining decisions made with AI.

**Using the Algorithmic Transparency Recording Standard**

The Algorithmic Transparency Recording Standard (ATRS) establishes a standardised way for public sector organisations to publish information about how and why they’re using algorithmic tools.

All central government departments and arm’s length bodies that provide public or frontline services, or routinely interact with the general public, must use the ATRS. This involves documenting information about any algorithmic tools used in decision-making processes, and making this clearly accessible to the public.

We also recommend the ATRS to other public sector bodies, such as local government, even if they’re not currently mandated to use it.

Even where a tool does not strictly fall within scope of the ATRS, we recommend publishing an ATRS record.

**If you’re using a third-party supplier**

Vendors of AI systems must be able to clearly explain:

- the steps they take to build tools
- the logic and assumptions built into their tools
- how their tools generate outputs

This explanation should include information about:

- the data used to train the AI model
- the function of the AI models
- the system’s intended purpose
- the steps they’ve taken to mitigate risks

Before entering into a contract, consider asking your supplier:

- how they engaged with users and affected communities across the development life cycle
- how they identified, evaluated and mitigated risks
- what the source of the data is
- how the data sets were created
- what data the model has been trained on
- if training data sets are sufficiently representative to facilitate fair performance
- where third-party data has been used to train the AI, if the organisation has a valid and lawful basis for processing
- if there are any known biases in the data or the trained model
- how accurate the system is
- if the system has been tested for differential performance on relevant demographic groups
- if the system is based on an LLM, what the observed rate of hallucinations is, and under what conditions they normally occur
- what benchmarks or other modes of model assessment and evaluation have been used to measure safety, reliability, robustness, performance, privacy preservation, toxicity and bias
- if there are any issues likely to affect quality

You should update the answers to these questions when significant changes are made to data sets, models, APIs or other relevant components that you’re procuring.

For further guidance on procuring AI systems, refer to the AI Playbook and the Responsibly buying AI guide for councils in England.

You should consider any tools you’re procuring from a third party which are intended to be used in decision-making processes. These tools might fall within the scope of the mandatory requirement to use the ATRS. At the stage, it’s helpful to ensure that the supplier is providing you with all the required transparency information requested in the ATRS.

You can also check the Responsible Handover Framework to identify the information needed for a successful AI system handover from supplier to buyer.

### Recommended actions

Your team should:

- explain the what, how and why of your project in plain language to a non-expert audience; if you cannot articulate how the use of data or AI solves a defined problem, you should consider alternative solutions
- maintain detailed records of the project – include the decisions that were made in its design, for example:
- how the project delivers positive social outcomes for the public
- what the user need is that it tries to address
- who the senior responsible owner of the project is
- how a relationship with a third-party supplier was set up
- your EIA and DPIA
- make information publicly available – consider where you can make information about a project or tool publicly accessible, such as on GitHub, in blogs, on GOV.UK or on your organisation’s webpage
- use the ATRS if your organisation is within mandatory scope, and consider publishing an ATRS record even if your organisation is not in mandatory scope
- give appropriate disclosure when AI has been used to produce an output – this concerns both internal and external uses of AI
- maintain detailed records of all data sources used, including collection methods, licenses and pre-processing steps
- publish DPIAs and EIAs where possible – refer to the Fairness and Privacy sections for more information
- maintain detailed records of all the design decisions and assumptions that went into the development of a solution
- create and regularly update assurance documentation that explains the model’s purpose, performance limitations and intended use cases – this might include model cards or data set cards
- if possible, publish your source code openly – for example, on GitHub
- build algorithmic tools with explainability in mind – consider how important explainability is for the intended use case, and the degree of explainability that would meet domain-specific expectations and regulation
- use technical methods for assessing the interpretability of machine learning models – you should have a good working understanding of their limitations:
- common explainability techniques such as SHAP (SHapley Additive exPlanations) and LIME (Local Interpretable Model-Agnostic Explanations) may be helpful in some cases, but may be ineffective for, and inapplicable to, LLMs and generative AI systems
- consult technical experts and state-of-the-art research when choosing appropriate explainability methods

## 5. Accountability

Accountability involves setting clear roles and responsibilities and being transparent about decisions. It means that people and organisations are responsible for the data they collect, use and share, and for the technology they build. It also means that if something goes wrong and a system or process harms someone, this can be raised and fixed.

Being accountable helps keep people safe, and ensures that data and AI is used fairly and responsibly. A lack of accountability or failure to uphold ethical standards can result in serious consequences, including: - unaddressed harm to people, such as unfair decisions - harm to public services - legal risks and repercussions - regulatory action - reputational damage and a loss of trust in organisations

### What accountability means in practice

You should take the following steps to establish and support accountability across a data or AI project.

**Set clear roles and responsibilities**

You need strong oversight and clear responsibilities to ensure accountability across the life cycle of your data or AI project. You must set out who is responsible at each stage of the project.

This includes naming:

- senior responsible owners (SROs) – as the primary risk owners for the project, they ensure a real policy or business need is being addressed, engage with stakeholders and assure ongoing viability
- data owners – data sets must have named data owners accountable for quality, access controls and life cycle governance
- data stewards – they should be responsible for metadata and day-to-day quality controls
- data custodians – they should be responsible for capturing, storing and disposing of data in line with the data owner’s requirements
- AI asset owners – they should be responsible for AI outputs, including model predictions and any generated data

For project governance to be effective, it’s essential that the people accountable have appropriate technical expertise and knowledge, and authority, to implement necessary changes. This is especially important for complex projects or those involving multiple suppliers, which is often the case with data and AI projects.

For more information, refer to the:

- Service Manual – which explains how to build a digital and data team
- Government Digital and Data Profession Capability Framework – which outlines the skills needed for any digital and data role
- guidance on the role of the SRO
- Government Project Delivery Functional Standard – which sets expectations for the management of government projects
- guidance on Data Ownership in Government – which sets out a data ownership model that formalises the roles of the people in government responsible for managing data throughout its life cycle

**Traceability and auditability**

Your project team should keep clear records to show how your data or AI system was designed, developed and used, who made a decision and the evidence they used. This will make your project accessible for audit, oversight and review by appropriate parties. It will help others check that your work is trustworthy, and that it meets legal and ethical standards.

For any project that uses data, your team must:

- name an SRO and data owner for the data
- establish who is responsible for each component of the project, including third-party vendors
- document lawful use and purpose of processing, including legal basis and a recording of processing activities
- register new data assets – either via organisational data catalogues, or cross-departmentally by designating Essential Shared Data Assets (ESDAs)
- record and retain audit trails of who has access to the data and why
- record all important decisions and maintain a process log with evidence of responsible data practices
- provide routes for people to raise concerns, complaints or request corrections

To ensure AI and algorithmic systems can be audited or reviewed, your team must: - record who is responsible for each part of the system, including suppliers - keep information about where the data came from and how it was used – from data collection and preparation, to training, testing and use - record decisions made during project design, model deployment and system deployment processes - keep clear records that show how the system was designed, developed, tested and implemented

This information should be easy to find and understandable to a range of stakeholders. For example, a data set factsheet can help explain how data was handled. The Algorithmic Transparency Recording Standard (ATRS) also provides a template for public sector organisations to document and share information about how and why they’re using algorithmic tools.

If you’re building an AI system, you should take steps to ensure that the system is explainable. For example, you can explain why a model or algorithmic tool has produced a particular outcome. There are some cases where it can be difficult to trace the inputs and outputs of AI systems, such as large language models (LLMs). The Transparency section has more information on explainability.

**Establish feedback mechanisms**

Upholding accountability means ensuring that people affected by the use of a data or AI system can:

- understand how decisions were made – this may include data sources, decision-making criteria and logic
- provide feedback
- contest outcomes that are incorrect
- seek redress if they‘ve been affected by erroneous or unjust outcomes – for example, by asking for the decision to be reviewed or corrected, especially in the case of automated decision making

You should create a clear mechanism for monitoring the ongoing use of your data or AI project. This involves evaluating how it’s used, and providing a feedback loop where users and operators can identify issues and send them back to the development team.

You should also set up a clear way of handling and responding to feedback, complaints and appeals.

Examples of feedback mechanisms might include:

- surveys and feedback forms
- reporting mechanisms integrated into the tool or service
- stakeholder workshops

Where appropriate, you should engage with civil society organisations for guidance on how to design and integrate feedback and redress mechanisms for your AI project or system.

**Maintain human oversight**

People must be able to monitor and influence how systems work, even when the system is partially or fully automated. People should remain responsible for the decisions they make when these are supported or informed by an AI system.

If your system includes automated processing, make sure there’s appropriate human oversight. This includes:

- recording how much of the process is automated and how much is controlled by people
- naming the roles and people responsible for oversight and for managing risks
- avoiding fully automated decisions where the outcome could significantly affect individuals or groups, and making sure a person makes the final decision in these cases
- if using LLM tools, ensuring someone is verifying outputs for incorrect information and potential biases

In some AI use cases, automated decision making can be difficult to avoid. For example, it would typically be impossible for humans to review every conversational output of an LLM-based chatbot. Here you should weigh the risks of incorrect or harmful outputs and resulting negative impacts against the benefits of using the system.

In some cases, where the risks of potential harm and incorrect outputs are high, the right choice might be to not use the system at all. In other cases, you may want to put risk mitigations in place – for example, providing easy access to human agents if a chatbot malfunctions or is unable to help users.

**If your project uses personal data** , you must meet your legal duties under the UK General Data Protection Regulation (UK GDPR). This includes:

- being responsible for how personal data is used
- showing how you meet the data protection principles
- completing and documenting Data Protection Impact Assessments (DPIAs)
- fulfilling transparency obligations – including the publication of privacy notices or fair processing notices
- enabling people to exercise their data protection rights

Your organisation’s data protection officer (DPO) or information assurance team should be able to advise on your data protection obligations.

**Accountability if you’re using a third party supplier**

If you buy a data-driven or AI system from a supplier, you must:

- make sure the supplier understands their responsibilities
- agree what risks they must manage
- ask them to share information about how the system works

As a baseline, make sure that any supplier maintains the same standards as would be expected from you if the system was developed internally. This applies to data governance, performance evaluation, data minimisation and legal accountability.

You should include the following responsibilities in the contract:

- product liability – suppliers may be liable if the system causes harm because it gives unsafe outcomes or fails
- data liability – if the system breaks data protection or other applicable law or misuses data
- algorithmic harm – if the system breaks equality law for discriminatory, biased or unfair outcomes, particularly in public services (such as social welfare or policing)
- security liability – liability for damage caused by insufficient security measures or third-party manipulation
- failure to meet contract terms – including penalties, clawback clauses and potential contract termination
- insurance – you can ask suppliers to have insurance that covers harm caused by AI

For more guidance on procuring AI technologies, refer to the:

- Buyer’s guidance on AI procurement
- Guidelines for AI procurement
- Responsibly buying AI guidance

Ultimately, it’s important to keep in mind that the public body remains responsible for all data and algorithm-assisted decisions or outputs, and their impacts.

### Recommended actions

Your team should:

- nominate an SRO, typically a senior decision maker, to be accountable for the project
- talk to your organisation’s DPO and ensure they have the necessary information, tools and authority to govern the project
- establish mechanisms for independent reviews of your project to review and challenge decisions relating to data and AI systems, where appropriate
- clarify legal responsibilities across the data and AI supply chain, ensuring that all parties involved in the data and AI project life cycle – from vendors and technical teams to system users – are acting lawfully and understand their respective legal obligations
- if you’re buying a system commercially, define detailed responsibilities and liability contractually
- publish information that’s accessible to technical and non-technical stakeholders, and explains:
- how your AI system works (including its purpose, data sources and decision logic)
- how the actions and decisions you’ve taken across the entire AI project life cycle have ensured that it’s ethical, lawful and trustworthy
- have mechanisms in place for users to provide feedback, such as reporting errors or contesting decisions that might be inaccurate or harmful
- establish a human-in-the-loop process to oversee and validate outputs and decisions where AI is used in risky or high-impact situations – this person or team should be able to identify risks and intervene, where appropriate

identify who is responsible for the outputs and decisions made by the AI systems you use, and assume responsibility if this is not clear – this includes interactions with LLM-based tools such as ChatGPT, Gemini and Copilot

## 6. Safety

In the context of data and data-driven technologies, safety refers to themes such as accuracy, security, reliability and robustness. It also covers topics such as the safety of researchers and research participants, and safe personal data collection and management.

In the context of AI, safety means ensuring that a system performs as intended across its life cycle, even in unexpected circumstances. This is particularly important in high-risk areas such as healthcare, policing and justice.

The scale and criticality of government services means they have the potential to cause widespread harm if they’re not designed with safety in mind.

If data-driven systems are not built safely, they can:

- perform poorly and produce incorrect results
- cause harm to individuals and society
- reduce trust in public services and organisations

Important concepts for data and AI safety are:

- accuracy – making sure that data is accurate and high quality, and that AI systems perform accurately
- security – protecting data and AI systems against unauthorised access, tampering and leakage
- reliability – ensuring that data pipelines and AI systems consistently deliver acceptable and expected results in all expected scenarios across the duration of use and deployment
- robustness – designing data infrastructure and AI systems to withstand unexpected inputs, adversarial attacks and failures across the duration of its deployment
- protection from harm – data use and AI systems must not cause harm to individuals, society or the planet
- controllability – maintaining human oversight over data and AI systems, including the ability to intervene and align outcomes with societal values

Find out more about AI safety principles in the Alan Turing Institute’s guidance on AI Safety in Practice and Understanding artificial intelligence ethics and safety.

### What safety means in practice

Safety considerations can emerge across a project life cycle – from initial research and data collection, to the downstream impacts of a system.

In the context of data collection, sharing and use, safety means:

- ensuring data is only used for lawful purposes
- handling data in a way that protects individuals’ privacy and minimises harm
- ensuring data is of high quality
- using secure systems for storing and processing data
- applying appropriate anonymisation techniques

In the context of data-driven tools and AI systems, safety means:

- designing data-driven systems that work as expected and do not cause harm
- testing systems to make sure they perform accurately and reliably under unexpected conditions
- keeping systems secure and protecting them from misuse

**Start with safe research**

Research is vital to design a project responsibly and robustly, and make sure that systems and products meet user needs. Research can help you understand fairness issues and build trust.

Research and data collection are often essential for improving government services and shaping new projects. But both quantitative and qualitative research can carry risks for participants.

You must consider the safety of both researchers and participants before starting a project. You should have safeguards in place and maintain them for as long as needed.

Qualitative research can carry risks if not planned carefully. This type of research involves collecting non-numerical data, such as:

- interviews
- focus groups
- direct observations

The safety of research participants in qualitative research is critical. Participants may be at risk of harm or distress, especially if the research involves sensitive topics. There may also be risks to their physical safety – for example, if taking part causes tension within their community or social group.

**Reduce risks for participants**

You must take steps to protect research participants. This applies to your team and to any third-party researchers you work with.

You should:

- make sure that participants understand the research and any risks involved
- only include participants who give clear, informed consent without pressure or coercion
- allow participants to withdraw at any time (with exceptions for situations like medical research where participant information is anonymised and aggregated and cannot be removed from the research data set)
- anonymise all data used in reports or analysis

Anonymising qualitative data can be difficult. Even if names, places or dates are removed, the detail in participants’ stories may still make them identifiable. You should take extra steps to protect their identity. The Service Manual has guidance on managing user research data and participant privacy.

### Reduce risks for researchers

Some research projects involve sensitive topics, such as child protection or adult safeguarding. These can be distressing for both researchers and participants. To reduce risk, you should:

- highlight any sensitive topics in workshop or interview plans
- set up a ‘safety check-in’ protocol to support staff after sessions, particularly for one-to-one or lone working
- use existing ethical guidelines and processes, such as the Service Manual’s guidance on researching emotionally sensitive subjects

In rare cases, researchers may be targeted by participants or others. If this happens, or if the risk is known in advance, put safeguards in place to protect staff.

The Government Analysis Function provides a list of resources related to conducting research and analysis in government.

**Safe data collection and management**

There are several safety risks related to the collection and management of data, including:

- poor data quality – including incomplete data, duplicated data, and insufficient or poor-quality metadata
- data leakage – the unauthorised exposure of personal or sensitive information
- data drift – the changes in the statistical properties of real-world data distributions over time, which can affect the performance of machine learning models trained on historical data
- data poisoning – a malicious act where a hacker compromises data sources during collection and pre-processing by introducing corrupted data

Data security principles and processes are required the moment you begin collecting data. Limiting the amount and sensitivity of data that you collect reduces the potential for harm if data is exposed. Principles like data minimisation, as covered in the Privacy section, are relevant to safety and security.

Loss or theft of personal data can have wide-reaching legal and financial consequences. It can also cause significant psychological harm to people affected. Working directly or indirectly with data in the public sector comes with a duty to protect the personal data you hold about individuals. Refer to the government’s personal data security principles when processing and sharing personal data.

If you’re working with any third-party suppliers to store, collect or process data, make sure they’re vetted and that they comply with the security requirements of your project. There’s guidance on security measures for AI systems in the AI Playbook for the UK Government.

**Ensure data is fit for purpose**

All civil servants have a responsibility to ensure that the data they manage and use is of high quality and fit for purpose. Data quality should be checked and validated across the data life cycle. This includes ensuring data is fit for purpose before, during and after data analysis or model development and deployment.

Refer to the Government Data Quality Framework for guidance on understanding, documenting and improving data quality, and for information about real public sector case studies. The framework sets out the main dimensions of data quality, including:

- completeness
- uniqueness
- consistency
- timeliness
- validity
- accuracy

Maintaining data quality is a continuous process. You should maintain clear documentation of any known limitations, biases and quality concerns. If using data for analysis and model development, you should conduct ongoing validation of outputs, especially where models are reused or retrained.

Tools such as data sheets or data set cards can be helpful in documenting information about data quality. The Transparency section has more information on this.

**Data and model poisoning**

Data poisoning, otherwise known as AI or model poisoning, is a type of cyberattack that involves hackers modifying or introducing new data points into a training data set.

Data poisoning attacks can be direct or indirect. Direct attacks involve deliberately manipulating a machine learning model to behave in a particular way. Indirect attacks aim to degrade the performance of models more generally. This could include inserting irrelevant or incorrect data into a training set, reducing model accuracy.

It can be difficult to determine if and how data poisoning has taken place, particularly when using an AI model from a third-party source. For example, poisoned models may function as expected until triggered by a specific prompt or scenario.

Data poisoning can occur in different ways across the data and AI life cycle, such as:

- collecting and using data from uncontrollable or unreliable sources, like social media or Internet of Things (IoT) devices
- weak access controls
- malicious actors modifying training data labels to reflect wrong information

**A data poisoning example**

A company builds a voice assistant that helps users control smart devices. To improve the system, the company invites users to help by transcribing voice recordings.

A competitor finds out about this and deliberately mislabels thousands of recordings. For example, they label recordings of users saying “turn the lights off” as “turn the lights on”.

Over time, the system learns the wrong behaviour. After an update, the AI assistant starts turning lights on when users ask for them to be turned off, and vice versa. This leads to a poor user experience and damages the company’s reputation.

**The impact of data poisoning**

The impacts of an AI model trained or fine-tuned with poisoned data are wide-ranging, including:

- security threats to the organisation deploying the model
- biased or harmful outputs being sent to users
- poor system performance and accuracy, such as misclassification

Reducing the risk of data poisoning should include technical safeguards and clear policies for data management.

Example steps include:

- using encryption and strict access controls to prevent unauthorised access to systems and data sets
- the Information Commissioner’s Office has guidance on encryption
- industry-standard encryption methods and protocols, such as advanced encryption standards (AES 256) and Transport Layer Security/Secure Socket Layer (TLS/SSL), also apply to AI systems, data sets and models
- conducting supply chain checks, as poisoned models often originate from pre-trained models that have been fine-tuned using poisoned or compromised data sources
- implementing strong validation techniques to check data set quality and accuracy – methods such as anomaly detection can help to detect abnormal outliers and extreme data points
- monitoring and auditing systems for signs of unusual behaviour, such as sudden drops in system performance

### Building safe AI systems

AI systems can behave in unexpected ways, especially if they’re designed poorly or deployed without adequate testing. Many AI systems work in complex and unpredictable environments. This makes it harder to build systems that are safe and reliable.

Elements to consider in the context of AI safety include:

- safety of data – ensuring that data used for AI model training and AI system operation is accurate, high quality and legally compliant
- this should include testing data for anomalies, identifying and addressing harmful biases, and documenting information about data sets
- safety of the AI model – ensuring that the model is technically robust and reliable, and performs accurately even in unexpected conditions
- consider testing and measuring model performance on validation data sets against metrics such as accuracy and precision, and fairness metrics
- safety of the AI system – ensuring that the AI system functions safely and as intended within its wider context, including with users and other systems
- continually monitor for unusual behaviour post-deployment, including any potentially harmful outputs

You should prioritise the technical objectives of accuracy, reliability, security and robustness from the outset. Building an AI system that meets these objectives requires testing, validation and re-assessment throughout its entire life cycle. It also requires maintaining human oversight and control.

You should run rigorous testing to identify potential failure modes for AI systems. This may include using semi-automated techniques, such as using adversarial models to develop prompts, or red teaming exercises, to record how models behave under unexpected scenarios.

If it’s not possible to make the system sufficiently safe for the intended use, even with available mitigations, because of the potential risks or failure modes, you should not use the system to address the problem.

If using off-the-shelf generative AI tools, you will likely need to put additional guardrails in place, such as pre- and post-prompt filters. While no generative AI system can be guaranteed to be entirely safe, these measures, combined with ongoing testing and monitoring, can help reduce risks to an acceptable level.

Consider adopting the following practices to make AI systems safer and more secure:

- be transparent – you should document information about models, data sets and system prompts, and make sure operators understand how the system works in different situations
- design for resilience – use backup components for critical functions so that the system can continue operating safely even if one element fails
- apply least privilege principles – distribute responsibility and prevent any single person from having too much control or access
- build in risk controls – build in ways for the system to slow down or stop if it starts to behave in unexpected or unusual ways
- establish multiple system defences – apply multiple safety measures rather than relying on just one, including a human-in-the-loop to review outputs
- continually evaluate security factors – you should continually reassess factors that might impact security, including training data sets, model complexity and supply chains

Find out more about AI safety and security in the Code of Practice for the Cyber Security of AI and the National Cyber Security Centre’s (NCSC) guidelines for secure AI system development.

There’s also guidance in the:

- Introduction to AI Assurance which explores AI assurance techniques
- Responsible AI Toolkit which lists various resources that support the safe and responsible development and deployment of AI systems
- AI Testing and Assurance Framework for Public Sector which sets out a practical approach for testing, evaluation and assurance of AI systems
- AI Playbook for the UK Government for information about the security and safety of AI systems

### Recommended actions

Your team should:

- make sure researchers and research participants are physically and emotionally safe – consider how a research topic could cause distress or discomfort, and reduce these risks by providing clear information, gaining informed consent, and allowing participants to withdraw at any time
- comply with security requirements and standards – new services, including AI systems, must comply with the government’s Secure by Design principles which help ensure that systems are secure throughout their life cycle
- apply data minimisation to limit the potential harms of a data breach – this means processing only the minimum amount of personal data necessary to achieve your purpose
- keep all data secure throughout the project, referring to the personal data security principles
- check for issues that could affect data quality, accuracy or reliability, such as data drift or model poisoning, by referring to the Government Data Quality Framework
- ensure human oversight and have strategies to intervene where necessary, especially in high-risk use cases of AI, so that humans can validate decisions and outputs
- run rigorous testing to identify potential failure modes for AI systems
- this may include using semi-automated techniques, such as using adversarial models to develop prompts, or red teaming exercises
- if it’s not possible to make the system sufficiently safe for the intended use, you should not use it to address the problem
- use available resources, including the courses on risks and ethics on Civil Service Learning and the AI Playbook

## 7. Transparency and explainability

The AI regulation white paper establishes that AI systems should be appropriately transparent and explainable.

Transparency is the communication of appropriate information about an AI system to the right people – for example, information on how, when and for which purposes an AI system is being used. A lack of transparency can lead to:

- harmful outcomes
- public distrust
- a lack of accountability and the ability to appeal

You must consider transparency issues before deploying an AI system.

Explainability describes the ability to clarify how an AI system arrives at a given output or decision, such as explaining what factors lead to a loan application being granted or denied. Explainability may be impacted by the technologies used to build a system. You should consider this when designing your system.

Ensuring transparency and explainability can be challenging in the context of AI. Transparency can be limited by proprietary and ‘black box’ commercial tools, while explainability may not be possible for certain forms of machine learning, or may only be achievable at the cost of performance.

When checking the transparency of your AI systems, you should consider the:

- technical transparency: information about the technical operation of the AI system, such as the code used to create the algorithms and the underlying data sets used to train the model
- process transparency: information about the design, development and deployment decisions and practices behind your generative AI solutions, and the mechanisms used to demonstrate that the solution is responsible and trustworthy. Putting in place robust reporting mechanisms, process-centred governance frameworks and AI assurance techniques is essential for facilitating process-based transparency
- outcome-based transparency and explainability: the ability to clarify to any user using or impacted by a service that utilises AI how the solution works and which factors influence its decision making and outputs, including individual-level explanations of decisions where this is requested
- internal transparency: retention of up-to-date internal records on technology and processes, and process-based transparency information
- public transparency: communication about the department’s use of AI systems, made available to the general public in an open and accessible format

All central government departments and certain arm’s length bodies that are in scope of the Algorithmic Transparency Recording Standard (ATRS) must use it to ensure transparency around the algorithmic tools used in decision-making processes by public bodies. We also recommend ATRS for use by other public sector bodies, although they are not required to use it yet. You can refer to additional standards and external resources. These include:

- the UK’s national public sector AI ethics and safety guidance, understanding AI ethics and safety, which outlines a process-based governance framework that can help project teams establish and document proportionate governance actions
- data and model cards or fact sheets, which can be used as a reference point when documenting information about AI models and the data sets used in training and testing. A good example of these are Google’s data cards and model cards
- the Information Commissioner’s Office (ICO), which also offers AI auditing consultation and support to government organisations. Refer to A guide to ICO Audit: Artificial Intelligence (AI) Audits (PDF, 156KB) for more information
- Explaining decisions made with AI guidance, which is the UK’s national AI explainability guidance co-produced by The Alan Turing Institute and the ICO. This details 6 types of explanations as well as documentation processes

### Practical recommendations

- Use existing standards and recording mechanisms such as the ATRS to communicate information about AI solutions to the general public. ATRS is particularly relevant if your tool is deployed, directly or indirectly, in decision-making processes.
- Clearly signpost when AI has been used to create content, is interacting with members of the public, or is used in decision-making processes that impact members of the public.
- Put in place evaluation and auditing structures, tracking data provenance, design decisions, training scenarios and processes.
- Implement transparency and auditing requirements for suppliers.
- Use external resources and emerging best practice, such as data cards and model cards for internal transparency.
- Make model outputs as explainable as possible, and avoid using less explainable AI methods in areas where explainability is essential.
- Consider the use of open source models, which provide more transparency about data sets, code and training processes.

## 8. Accountability and responsibility

Ensuring accountability and responsibility in the context of AI means that individuals and organisations can be held responsible for the effects that the AI systems they develop, deploy or use, have on people and society.

You must think about this at the start of your project to:

- encourage mindful creation and usage of AI systems
- ensure that people who design and deploy AI systems can be held accountable for their outputs and impacts

Accountability mechanisms will help you address and remediate issues when an error occurs. This involves establishing which parties are responsible at each stage of the system’s life cycle. Governance mechanisms may help to establish clear guidelines and structures for the development and deployment of AI systems. Refer to the Governance section for more information.

To establish accountable practices across the AI life cycle, you should consider 3 key elements: answerability, auditability and liability.

### Answerability

You should establish a chain of human responsibility across the AI project life cycle, including responsibility throughout the supply chain. In cases of harm or errors caused by AI, you need to establish recourse and feedback mechanisms for affected individuals.

Identifying the specific actors involved in AI systems is vital to answerability. This includes model developers, application developers, policymakers, regulators, system operators and end-users. In each case, you must define their roles and responsibilities, and align these with legal and ethical standards.

### Auditability

You should demonstrate the responsibility and trustworthiness of your development and deployment practices by:

- upholding robust reporting and documentation protocols
- retaining traceability throughout the AI project’s life cycle

Auditability is the process of documenting every stage of the AI innovation life cycle – from data collection and base model training to implementation, system deployment, updating and retirement – in a way that’s accessible to relevant stakeholders and easily understood.

### Liability

You should make sure that all parties involved in the AI project life cycle, from vendors and technical teams to system users, are acting lawfully and understand their respective legal obligations.

As an end-user, being accountable means that you take responsibility for a system’s outputs and its potential consequences. You should check that outputs are accurate, non-discriminatory, non-harmful, and do not violate existing legal provisions, guidelines, policies or the provider’s terms of use.

You must also put the necessary oversight and human-in-the-loop processes in place to validate output in situations with high impact or risk. Where these risks are too high, you must reconsider if AI should be used at all. Refer to the Identifying use cases for AI section for more on this.

Ultimately, responsibility for any output or decision made or supported by an AI system always rests with the public organisation. Where AI is bought commercially, ensure that vendors understand their responsibilities and liabilities, put the required risk mitigations in place and share all relevant information.

### Practical recommendations

- Follow existing legal provisions, guidelines and policies as well as the provider’s terms of use when developing, deploying or using AI.
- Clearly define responsibilities, accountability and liability across all actors involved in the AI life cycle. Where AI is bought commercially, define detailed responsibilities and liability contractually.
- Nominate a senior responsible owner (SRO) who will be accountable for the use of AI in a specific project.
- Where AI is used in situations of high impact or risk, establish a human-in-the-loop process to oversee and validate outputs and decisions. Make sure that these people can effectively identify risks and intervene, where appropriate.
- As an end-user, assume responsibility for the outputs and decisions made by the AI systems you use.
- Adopt a risk-based approach to the use of AI and consider whether it’s appropriate to use AI in high-risk applications.

Use assurance techniques to evaluate the performance of AI systems. The Introduction to AI assurance provides a useful starting point, and the Portfolio of AI assurance techniques offers real-world examples.

## 9. Contestability and redress

The principles of contestability and redress refer to the mechanisms through which AI systems and their outputs or decisions can be challenged, and how impacted individuals can seek remedy.

Contestability and redress are important because they help identify and correct ethical issues in AI systems after deployment. You must design appropriate mechanisms before deployment, and continue to maintain them throughout the full life cycle of your AI system.

These principles are interlinked with transparency and explainability requirements, as public awareness of the use of algorithms and effective explainability of AI systems are essential for questioning or challenging their use or outputs.

You should make people aware when an AI system is used, and clearly signpost mechanisms for contestability and redress to impacted individuals. These include:

- public awareness: to enable users to contest and seek redress about your AI system, you must ensure that they are aware of the presence of the AI system and the function that it plays in the services that they’re interacting with. This includes making users aware of mechanisms for contestability and redress clearly and in a timely fashion
- mechanisms for appeal: you must establish and promote clear and accessible mechanisms for people to challenge the decisions made by AI systems, and ask wider questions concerning the training, deployment and impacts of AI systems employed by the UK government
- change processes: you must ensure that mechanisms are in place to investigate any areas highlighted by users, and make changes to or decommission AI systems if unacceptable risks or harms are identified

Though contestability and redress mechanisms offer a route to mitigate harms, by themselves they do not sufficiently ensure the responsible use of these technologies, as harms may not be apparent to all who are impacted. Adhering to the principles discussed in the Using AI safely and responsibly section will help you identify risks before harms occur.

### Practical recommendations

- Put mechanisms in place for users or impacted individuals to report instances of potential risk or harm relating to AI systems.
- Nominate one or more SROs to be responsible for monitoring reports and implementing adequate changes throughout the AI system’s life cycle.
- Ensure that routes for reporting risks or harms are clearly disclosed, and signposted to users at the point where they are, directly or indirectly, interacting with or impacted by an AI system.
- Where possible, provide impacted individuals with the option to contact the responsible team directly.
- For each project using AI, ensure you allocate adequate resources to respond to messages received through public communication channels and make changes where necessary across the life cycle of the system.
- Create contingency plans to maintain essential services in the event that an unacceptable risk is identified and the use of an AI system needs to be temporarily or permanently stopped.

## Sources

- Microsoft, Generative AI for Beginners: Using Generative AI Responsibly
- Data and AI Ethics Framework (gov.uk)
- AI Playbook for the UK Government (gov.uk)
