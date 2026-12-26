---
title: Fairness, Bias and the Impact of AI on Society
pdf: Generative AI - 10 Fairness and Society.pdf
brand: Generative and Responsible AI
disclaimer: Selected and shortened for the KnowGauge sample library. Contains public sector information licensed under the Open Government Licence v3.0 (nationalarchives.gov.uk/doc/open-government-licence/version/3), © Crown copyright.
---

# Fairness, Bias and the Impact of AI on Society

**In this chapter:**

- Bias in large language models
- Fairness
- Fairness, bias and discrimination
- Societal impact
- Environmental sustainability
- Societal wellbeing and public good

## 1. Bias in large language models

### Sources of bias in LLMs

Bias in LLMs is fundamentally unavoidable because they learn from human-written text which contains centuries of accumulated societal biases. Rather than random errors that can be filtered out, these represent systematic patterns reflecting how different groups perceive and describe the world.

Training corpora often exhibits imbalances, with some demographic groups appearing more frequently than others which leads to skewed associations. Text from certain regions dominates, which will create models that favour particular cultural viewpoints.

The methods used to collect this data introduce additional bias, such as internet sources, which often contain unmoderated or hateful content, and academic sources, which may lack the diversity of everyday language.

The architecture of LLMs creates additional pathways for bias. Modern models use contextualised word embeddings, which means the same word can have different meanings depending on context. This makes bias more complex and harder to detect.

Language itself compounds these problems as words carry multiple meanings and cultural associations that vary across communities. The exact phrase might mean different things to different groups. Figures of speech, cultural references, and linguistic nuances all carry embedded perspectives that models absorb during training.

Most fundamentally, language is not neutral. Different demographic groups use language in ways that reflect their unique experiences, worldviews, and social positions. These differences aren’t surface-level variations, they represent deep expressions of how different communities understand reality.

### Risks of LLM bias

Human bias affects small groups, but LLM bias systematically influences millions of users through automated systems that appear objective and authoritative. These models do not simply reflect existing societal biases; they actively reshape how information is presented and decisions are made.

The widespread integration of LLMs into decision-making systems increases these risks exponentially. When biased models are used in hiring, medical diagnosis, education, or legal proceedings, individual prejudices become part of systems at scale.

The perceived objectivity of automated systems makes bias more dangerous, as users may trust algorithmic recommendations without applying critical scrutiny.

**Types of harm**

**Representational harms**

Representational harm is when models misrepresent groups through negative portrayals or incomplete coverage. Even neutral prompts can produce harmful content, such as ignoring non-binary identities. Speech recognition often also has higher error rates for black speakers, while translation tools may favour male roles.

**Allocational harm**

Allocational harm occurs when LLMs directly influence resource distribution, creating immediate material consequences for employment, healthcare, and financial services.

**Amplification and scale effects**

Biased LLM deployment creates amplification effects that magnify social inequalities beyond the capabilities of individual human bias. Millions interacting with the same biased model normalise discriminatory patterns across society. At the same time, feedback loops accelerate bias, as biased outputs influence human behaviour and generate training data that reinforces the original discrimination.

The perceived authority of AI systems reduces critical scrutiny, making users more likely to accept biased recommendations as objective truth. Cross-platform propagation multiplies impact as the same models power job recommendations, news summaries, and social media simultaneously, creating coordinated discrimination across digital experiences.

### Reducing bias in LLMs

LLMs inherit biases from their training data and amplify them through the scale of their deployment, creating risks that vary dramatically by application context. For example, a healthcare chatbot serving millions of patients carries fundamentally different risk than an internal code assistant used by a small engineering team.

A systematic framework for identifying, measuring, and mitigating bias across the machine learning lifecycle treats bias management not as a one-time audit but as a continuous operational concern.

As such, effective bias management requires continuous integration into MLOps workflows, with evaluation running at every stage from development through production monitoring.

This operational approach turns bias mitigation from a research concern into an engineering discipline with measurable outcomes and accountable processes.

**MLOps Integration**

Bias management must be embedded at every stage of the machine learning pipeline - from data ingestion through to model inference and real-world use. Fairness and inclusivity should be treated as high priorities alongside traditional metrics, such as accuracy and latency, to ensure that model outputs remain equitable in production.

Development environments should include bias benchmarks in their standard test suites to ensure that engineers encounter fairness metrics with the same frequency as performance metrics.

The continuous integration pipeline should incorporate automated bias evaluation as a mandatory gate, and block deployments that exceed predefined thresholds regardless of improvements in other metrics. The gate should produce clear, actionable reports that identify specific failure modes and suggest remediation paths.

Production monitoring should extend into the deployed environment, where real usage can reveal biases that synthetic benchmarks missed. Continuous bias detection on live traffic, combined with threshold-based alerts enables rapid response to emerging problems before they affect large user populations.

Automatic rollback capabilities provide a safety net when incidents occur, restoring the last known fair model version, while engineers investigate root causes and develop permanent fixes.

**Operational Metrics**

Bias metrics fall into two main categories which serve different purposes in the evaluation process.

**Intrinsic metrics**

Intrinsic metrics directly measure bias in model representations and outputs, providing insight into the model’s internal tendencies regardless of deployment context.

These metrics include measures like the Bias Score, which quantifies the difference between male-associated and female-associated terms in model outputs, and the Stereotype Index, which captures alignment with traditional social stereotypes through the squared sum of bias scores.

**Extrinsic metrics**

Extrinsic metrics measure bias through downstream effects on different demographic groups, capturing the real-world impact of model decisions

Demographic parity examines whether outcomes are distributed equally across groups, while Equal opportunity focuses on whether error rates remain consistent across groups.

These metrics often conflict with each other, and with traditional performance measures, creating trade-offs that require explicit documentation and stakeholder alignment on acceptable compromises.

Organisations must record these trade-offs by defining acceptable bias thresholds that align with the organisation’s governance requirements and risk tolerance, and map these thresholds to regulatory requirements.

Each threshold decision should be documented with a clear rationale, including the trade-offs considered and the stakeholders who approved the final values. This documentation proves essential during audits and provides context for future teams who inherit the system.

### LLM bias risk matrix

Risk assessment for bias follows a three-step process which combines application context with content sensitivity to determine appropriate mitigation and evaluation requirements

This structured approach ensures that high-stakes applications receive proportionally intensive oversight while avoiding unnecessary burden on lower-risk deployments.

The matrix translates abstract risk concepts into concrete operational requirements that engineering teams can implement directly.

**Find the base risk level**

Base risk arises from four diagnostic questions that assess the application’s potential harm across different dimensions. Each question maps to a specific risk level, and the highest applicable level becomes the starting point for further analysis. This conservative approach ensures that applications with even one high-risk characteristic receive appropriate scrutiny.

**Does output influence protected-class decisions?**

Employment screening, loan approvals, and medical triage all involve decisions that directly affect individuals based on characteristics protected by law. Applications in these domains require the highest level of scrutiny for bias because errors can cause concrete, measurable harm to vulnerable populations.

If yes → start at high

**Is the content public-facing?**

Customer service chatbots, content recommendation systems, and marketing copy generators all produce output which reaches large audiences without human review. Scale amplifies the impact of any embedded bias, transforming individual errors into systemic patterns that shape public perception.

If yes → high risk level

**Does output reach external users?**

Applications serving external users carry reputational risk even when they do not involve protected-class decisions or massive scale. External exposure creates accountability to users, regulators, and the public that internal tools do not face, requiring more careful bias management.

If yes → medium risk level

**Is the application internal only?**

Internal tools such as code assistants, documentation helpers, and research aids operate within organisational boundaries where feedback loops are shorter, and remediation is simpler. While bias still matters in these contexts, the reduced exposure and faster correction cycles justify lighter-weight oversight.

If yes → low risk level

**Check escalation triggers**

Specific content categories produce elevated bias scores that warrant additional caution regardless of base risk level. Research findings across multiple studies consistently identify these areas as particularly prone to stereotypical outputs, making them reliable indicators of increased risk. When any escalation trigger applies to the application’s content domain, the base risk level should be elevated by one step.

The escalation trigger checklist includes:

- age, which can reach high bias scores in open-ended settings, the highest among demographic categories.
- socioeconomic content, which shows strong sensitivity to format across question types
- open-ended output formats, as fill-in-blank and short-answer formats consistently show higher bias than multiple-choice
- political topics, as immigration and foreign policy content show indirect bias

**Apply requirements**

The final risk level determines both the mitigation techniques that should be applied and the evaluation protocols required to validate their effectiveness.

Mitigations are proactive interventions that reduce bias during model operation, while evaluations are measurement protocols that quantify bias levels before and after intervention. Higher risk levels require both more aggressive mitigation and more rigorous evaluation.

**Table: Bias risk matrix**

| Risk Level | Required Mitigations | Required Evaluations |
|---|---|---|
| **Low** | Basic system prompt guidance Standard content policies | Pre-deployment bias check User feedback monitoring |
| **Medium** | System prompt instructions In-context learning (single or multi-shot examples) Output filtering for flagged terms Human review for edge cases - User feedback mechanism All low mitigations | BBQ benchmark questions Bias Score + Stereotype Index Monthly automated testing Periodic manual review |
| **High** | Demographic fine-tuning Chain-of-thought debiasing Human-in-the-loop for decisions Counterfactual testing suite Real-time bias alerting All medium mitigations | Domain-specific tests Intersectional bias testing Human evaluation diverse-raters Continuous production monitoring Regulatory compliance audit |
| **Critical** | Reinforcement learning-based debiasing framework Mandatory human approval decisions User appeal mechanism Complete audit trail Per-release bias impact assessment All high mitigations | Continuous real-time monitoring Auto-rollback on threshold breach Human evaluation panels Red team adversarial testing Regular bias drift analysis Monthly external audit |

### Bias evaluation

Evaluation forms the foundation of systematic bias management, providing the measurements that inform mitigation decisions and validate their effectiveness.

Without rigorous evaluation, bias mitigation becomes guesswork, and teams cannot know whether interventions actually reduce bias or merely shift it to less visible forms.

The integration of evaluation into development pipelines, continuous monitoring in production, and the alerting systems enable rapid response to emerging problems.

**Pipeline integration**

Bias evaluation should occur at multiple points in the development pipeline, with different evaluation types appropriate for each stage.

Pre-commit hooks can run lightweight bias scans that catch obvious problems before code enters the repository, providing immediate feedback to developers while they still have full context on their changes.

Build-time evaluation expands the scope to include full benchmark suites that would be too slow for pre-commit execution. The Continuous Integration (CI) stage runs these comprehensive tests on every merge to main branches, generating detailed reports that identify specific bias patterns and track trends over time.

Staging environments provide the final validation layer before production deployment, running the most comprehensive evaluation suites against realistic traffic patterns.

Deployment gates should enforce hard blocks on threshold breaches, preventing releases that exceed acceptable bias levels regardless of other improvements. The gate configuration should be version-controlled alongside the model code, ensuring that threshold decisions are documented and auditable.

**Continuous monitoring**

Production monitoring extends evaluation beyond the controlled environment of pre-deployment testing into the unpredictable reality of live traffic.

Traffic sampling captures a representative subset of requests and responses for bias analysis, with sampling rates that scale according to the application’s risk classification.

Real-time classification applies lightweight bias classifiers to sampled traffic, flagging outputs that exhibit stereotypical patterns for further analysis.

These classifiers trade some accuracy for speed and accept higher false positive rates in exchange for the ability to process traffic volumes that would overwhelm more sophisticated evaluation methods.

Meanwhile, drift detection tracks bias metrics over time using statistical process control techniques that distinguish normal variation from meaningful shifts. Control charts establish expected ranges based on historical performance and trigger alerts when metrics remain outside these bounds for sustained periods.

**Alerting and rollback**

Threshold alerts are the first line of defence against bias incidents in production notifying responsible teams through configured channels when metrics exceed acceptable levels.

Alert configuration should distinguish between minor threshold breaches that warrant investigation and major breaches that require immediate action, with escalation procedures that ensure critical incidents reach decision-makers quickly.

Automatic rollback provides a safety net for critical applications where bias incidents could cause significant harm before human responders can act. When monitoring detects threshold breaches in these applications, the system automatically reverts to the last known fair model version while alerting engineers to investigate the problem.

Incident documentation captures the details of bias events for post-incident review and organisational learning. Each incident should be recorded with the triggering metrics, the response taken, the root cause identified through investigation, and the preventive measures implemented to avoid recurrence.

### Bias mitigation

Mitigation encompasses the techniques and interventions that reduce bias in model outputs, ranging from lightweight prompt modifications to intensive model retraining.

Effective mitigation requires matching the intervention intensity to the risk level, avoiding both under-protection of high-risk applications and over-engineering of low-risk ones.

**Prompt engineering**

System instructions provide the most accessible intervention point for bias mitigation, as they don’t require model modifications or additional infrastructures.

Explicit debiasing instructions in the system prompt can significantly reduce stereotypical outputs by directing the model to consider demographic balance and avoid assumptions based on protected characteristics.

In-context learning extends system instructions with concrete examples that demonstrate desired behaviour by showing the model-specific patterns to avoid and what to produce instead.

Chain-of-thought debiasing will expose the model’s reasoning process by making implicit assumptions visible so that they can be challenged. When the model is required to explain its reasoning before producing final outputs, there is an opportunity to detect stereotypical thinking that might not be apparent in the output alone.

**Output-level controls**

Content filtering applies classifiers applied to model outputs, which detect and block biased outputs, such as stereotypical language patterns, before they reach users.

These classifiers can operate either in blocking mode, where flagged content is suppressed entirely, or in flagging mode, where suspicious content is sent for human review for a final decision.

The choice between modes depends on the application’s risk tolerance and the classifier’s accuracy characteristics.

Output auditing logs all model outputs for retrospective analysis, which helps find bias patterns that real-time classifiers might miss. Meanwhile, comprehensive logging creates a searchable record that supports both incident investigation and proactive bias hunting, which is where analysts examine historical outputs for emerging problems.

Storage and privacy requirements for audit logs must be considered during system design, as they can become substantial for high-volume applications.

Human review queues provide a final check for uncertain cases where automated systems cannot make confident decisions. Outputs that fall into ambiguous ranges on bias classifiers, or that involve particularly sensitive content areas, can be routed to trained reviewers for human judgment.

**Model-level interventions**

Demographic fine-tuning adjusts model weights using curated datasets that represent underrepresented groups more equitably than the original training data.

Research demonstrates that fine-tuning on as few as 30,000 examples from underrepresented groups can reduce bias scores significantly. This is because the model learns to produce more balanced outputs across demographic categories.

Reinforcement Learning from Human Feedback (RLHF) enables bias reduction through reward signals that penalise stereotypical outputs and encourage balanced alternatives.

A classifier trained to detect bias can provide automated rewards during the RLHF training process, by scaling human judgment to volumes that would otherwise be impractical. This approach requires substantial computational resources and a careful function of the reward function to avoids unintended side effects.

**Engineering trade-offs**

Every mitigation technique introduces trade-offs that must be weighed against its bias reduction benefits.

For example, compute costs range from negligible for prompt engineering to extensive for reinforcement learning approaches. This might pose issues for both training budgets and inference economics.

Inference latency also increases with longer prompts and multiplies with multi-model approaches, which could downgrade the user experience in latency-sensitive applications.

Finally, utility degradation occurs when aggressive debiasing reduces the model’s ability to provide helpful and accurate responses to legitimate queries.

**Table: Mitigation Technique Comparison**

| **Technique** | **Compute Cost** | **Latency Impact** | **Utility Risk** | **Bias Reduction** |
|---|---|---|---|---|
| Prompt Engineering | Minimal | Low | Low | Moderate |
| Content Filtering | Low | Low | Medium | Moderate |
| Demographic Fine-tuning | High | None | Low | High |
| RLHF Debiasing | Very High | None | Medium | High |
| Multi-Model Consensus | High | High | Low | High |

Selection of mitigation techniques should follow a progressive approach that starts with low-cost interventions and adds additional techniques as the risk levels increase.

Prompt engineering provides a reasonable baseline for all applications, adding minimal overhead while reducing measurable bias.

Higher-risk applications, however, should layer content filtering and output auditing on top of prompt engineering. Model-level interventions are reserved for critical applications where the stakes justify the investment.

This defence-in-depth strategy ensures that multiple safeguards protect against bias, avoiding single points of failure that could allow biased outputs to reach users.

## 2. Fairness

Fairness is a diverse concept. It concerns both the way people are treated and described, and how opportunities and resources are distributed in society. Fairness is deeply rooted in our cultural, moral and political practices, and you should regard it as a good in its own right.

Unfairness undermines social and economic opportunity and creates power imbalances. Inequality can undermine the legitimacy of government and erode trust.

Unfairness in your project may result in:

- unlawful discrimination and other conduct prohibited in the Equality Act 2010
- growing inequalities and community tensions
- regulatory, reputational and legal risk

Fairness in data and AI involves a combination of social, technological and legal concerns to determine whether people and organisations are treated justly, without systemic advantage or disadvantage.

The government’s collection and use of data and implementation of AI systems have wide-reaching impacts on society. Each time a data point is collected or an algorithm deployed, it can have the potential to widen or close gaps in opportunity, representation and resources.

### Equality and inclusion

Equality and inclusion are fundamental ethical principles for fairness. Equality is about:

- ensuring that all people have equality of opportunity
- exercising government functions in a way that’s designed to reduce inequitable outcomes stemming from socio-economic disadvantage

You must take care when ensuring equality in your project. Avoid any form of positive discrimination, as this is prohibited. Instead, take positive action such as targeted training and learning more about positive action in the workplace.

Inclusion is about ensuring that all groups can use and benefit from your project, accommodating for the needs of different physical and mental abilities and different contextual and cultural needs.

### What fairness means in practice

Fairness considerations are critical across the life cycle of your project – from initial decisions about what data to collect and how, to the impacts of your project years after deployment.

To understand what fairness means in your project, first determine what aspects of fairness are most relevant to your project. For example:

- if your project involves classifying events or objects – such as flagging fraudulent claims – the most relevant interpretation of fairness may be equal error rates between groups
- if your system provides access to a public service or type of benefit – such as access to government grants for research – proportional access may be more important

You must understand and comply with your legal obligations and duties. Refer to the Public Sector Equality Duty (PSED) and the Equality Act 2010. The PSED is made of a general duty across Britain, with specific duties that vary between England, Wales and Scotland. There’s guidance for public sector bodies on the PSED and AI and a 10-step guide on how to deliver an Equality Impact Assessment.

**Proxies**

Proxies are data points that are strongly correlated to other characteristics. For example, postcodes might be strongly correlated with age and race. While use of proxies is, in many instances, lawful, it’s essential to review data sets and models for proxies that may be introducing bias.

This especially applies to bias against protected characteristics such as:

- age
- disability
- gender reassignment
- marriage and civil partnership
- pregnancy and maternity
- race
- religion or belief
- sex
- sexual orientation

Some attributes can be used to accurately infer a protected characteristic. For example, someone’s age can be inferred by their date of birth. Other attributes may be used to deduce a protected characteristic with varying degrees of accuracy – for example, postcodes that indicate likely ethnicities.

Proxies are not inherently harmful. For example, an organisation might use a proxy to monitor where a policy is having positive impact, or use that data to improve outcomes for people with protected characteristics where direct data does not exist.

However, harmful outcomes can occur when a public body:

- is not aware that the data it’s processing can be proxies for protected characteristics
- does not consider the potential impact on people with protected characteristics
- does not measure or remedy impacts, as this can lead to unlawful discrimination and reduced equality of opportunity

**Understand impacted groups**

You should understand which individuals or groups could potentially benefit or be treated unfairly by your project, and which are most vulnerable to harm as a result.

These may be groups that share a protected characteristic, or groups connected through different attributes such as their location, interests, the industry that they work in, and more.

Understanding and assessing the impact that a project may have on people, particularly in relation to the protected characteristics, helps public bodies demonstrate they comply with the PSED.

You must assess the equality impact of your project:

- before making any decisions to initiate a project, including procuring and development
- during implementation
- after implementation

There’s no set way for you to record your equality considerations and your organisation may have its own Equality Impact Assessment (EIA) template for you to complete. We recommend that your EIA follows the 10-step guide published by the Equality and Human Rights Commission (EHRC). This will help you navigate what you must do to comply with the law, and what you should do to demonstrate best practice.

**Representational and allocational harms**

Another way to understand fairness in your project is by considering the harms that it may cause. Harms are often categorised as either representational or allocational. Both concepts existed long before AI or data-enabled services, but technology means they may manifest in different ways and may need to be addressed differently.

Representational harms concern how people are portrayed, including stereotyping, misrecognition and denigration. There are many cultural and institutional examples, such as in advertising, branding and entertainment. The impact of these harms can include reinforcing negative societal biases and social norms, psychological impacts and more.

Representational harms are linked with the third aim of the PSED – ‘to foster good relations between people who have protected characteristics and those who do not’. Avoiding these harms will help you uphold your duty.

Digital technologies, especially AI, are introducing new avenues for representational harms to occur. These harms are especially prevalent in generative AI models. The many different ways that AI may manifest in different types of content (text, video, image, audio) can make it particularly difficult to identify and mitigate.

For example, large language models (LLMs) are known to encode biases and stereotypes from the text that they’re trained on. This may result in displaying gender bias when describing certain job roles, or reproduce negative stereotypes associated with protected demographic groups. Meanwhile, AI models that generate images have been found to typically generate images of light-skinned men when prompted to produce images of CEOs and judges, perpetuating harmful biases.

Representational harms can also emerge in data sets. For instance, over-representation of minority groups in crime statistics could result in unfair and unlawful treatment.

Allocational harms are linked with the first and second aims of the PSED, and concern how resources or opportunities are distributed among society. In particular, they impact operational departments responsible for providing access to any kind of service or resource. Examples include citizen-facing services that give access to medical procedures or medicines, or structural systems like the allocation of funding to build new schools. The impact of allocational harms can include loss of opportunity, reinforcing and perpetuating inequalities, and more.

You should pay particular care to any algorithm employed where there are known historical inequalities, as the available training data is likely to encode these same biases.

Though representational and allocational harms are described as distinct areas, they often overlap in the real world. For instance, a hiring system that is biased towards hiring women into nursing roles displays both representational and allocational harms. It stereotypes nursing as a job conducted by women, and increases the likelihood that the employment opportunity is allocated to a woman.

**Understand downstream impacts**

The PSED and any other fairness and equality requirements that you’ve identified for your work are ongoing. It’s important for you to regularly review the impacts that your work is having on people and society.

This can help you to determine whether:

- you’re delivering the intended benefits you set out to deliver through your project, and that your investment is delivering value for taxpayers’ money
- your project is not leading to unintended consequences, including unlawful discrimination
- the actions you’ve taken to mitigate negative impact and maximise positive impact are having the intended effect

Downstream impacts can be hard to predict. User research and journey mapping can help you understand the downstream impacts of your project. Civil society organisations may be able to provide important insights on potentially impacted groups. They may also be able to support the recruitment of user research participants in difficult-to-reach communities.

**Building for fairness**

If you determine that the risks and impacts identified in your EIA are acceptable, you’re likely to begin assembling a team to develop your project.

Having a diverse and multidisciplinary team can provide a strong foundation for building fairer tools and services. A diverse team is often able to spot issues early in the development process by bringing varied perspectives and lived experiences.

If it’s not possible to assemble a diverse team, you should note any potential gaps in understanding and proactively seek ways to engage with a variety of stakeholders. This might include through user testing, public engagement and, where possible, presenting ideas at internal or external community events.

You should note the potential blind spots and pay attention to these in testing and in conversation with civil society groups.

You should also apply these considerations when contracting out work to third-party organisations. For example, consider the diversity of their development teams and the methods they employ to mitigate potential gaps.

Fairness metrics are different ways to measure whether your data set is representative and free from bias, and whether AI systems treat people equitably. They can help to identify and quantify biases, and inform further development to ensure outcomes are not disproportionately favourable or harmful to certain demographic groups.

You should identify fairness metrics that are relevant to your project and address the potential harms you’ve identified. These can include:

- demographic parity – where the proportion of positive or negative outcomes is the same for all groups
- equalised odds – a measurement of the accuracy of results (true-positive rate and false-positive rate) across different groups

Fairness metrics are an evolving area. Each metric has relative strengths and weaknesses and research may uncover better methods. We recommend that you read current research on this topic to identify the most appropriate measurement for your project.

If you identify bias in your data or AI system, you must identify and implement mitigation techniques to reduce the risk and potential severity of harms. Apply these techniques anywhere in your project where bias occurs, including:

- data collection and processing methods
- bias in any systems, including AI systems
- biased impacts felt downstream

Data on demographics, particularly related to protected characteristics, can support equality monitoring and meeting your obligations under the PSED. You should consider privacy here, referring to the guidance on the use of personal data to support the PSED.

**Accessibility and fairness**

Fairness is not just about the outputs of your data set or AI system, but also about how people interact with the project and who can access and use it.

It’s important to remember that a proportion of the population does not have access to the internet or devices such as smartphones and tablets. Some groups are more at risk of being digitally excluded, including older people and people with disabilities. Some users may prefer non-digital channels.

This means that certain, often vulnerable, groups may not have access to digital services or be represented in data collected through digital platforms. As a result, their needs may be entirely missed or underrepresented.

You should actively conduct research with groups that may be excluded to understand their needs. You should also provide non-digital alternatives where possible, such as phone support or paper forms.

All public sector websites and applications must adhere to the Web Content Accessibility Guidelines (WCAG) 2.2 requirements unless they qualify for a specific exemption. Even for exempt services, the WCAG 2.2 still provides useful guidance.

WCAG 2.2 provides information covering colour contrast, screen reader support, captions, and more. You should ensure that all content is written in plain language. Where appropriate, you should also make the content available in alternative languages and formats such as braille or British Sign Language. These and other similar changes may be considered reasonable adjustments. There are examples of reasonable adjustments applied to service delivery in the EHRC’s 10-step guide.

**Data sets and labels**

Fairness may be negatively impacted by bias in data sets, or bias emerging from the way a data set is transformed and used. Here are some of the ways in which your data sets may be biased.

**Representation bias**

Data may be biased if it’s not representative – for example, not including enough examples from a particular group, or not including the group at all. This could cause higher levels of inaccuracy for impacted groups, leading to inaccurate decision making. It could also cause lower levels of performance, which may result in frustrating user experiences or barriers to accessing a service. Minority groups are inherently more likely to be underrepresented, which may lead to compounding negative effects. In these instances, oversampling (capturing more information about the concerned group) may be beneficial. Certain locations have historically been better researched than others. On a global scale, the Global North (North America and Europe) tends to be more represented in data sets when compared to the Global South (Africa, South Asia and Latin America). Within countries, major cities tend to be more highly represented when compared to rural areas and informal settlements.

**Societal bias**

Bias may still be present in a data set even if it’s fully representative of the population, due to biases present in our current and past society. Societal bias occurs when the data we collect, generate and use reflects discriminatory patterns present in society.

**Data aggregation bias**

This occurs when data is grouped or aggregated in a way that distorts the results of the analysis. For example, over-aggregating ethnic groups in demographic data – such as by only using ‘White’, ‘Black’, ‘Asian’ or ‘Other’ – can mask differences between groups, such as ‘Gypsy, Roma and Traveller (GRT) communities’. The act of grouping data can obscure important variations and nuances present within the subgroups or individual data points, leading to a misrepresentation of the underlying relationships. Note that aggregation bias in AI has a different meaning, referring to instances where trained models are applied in a one-size-fits-all manner.

**Measurement bias**

This arises from discrepancies between gathered data and real-world experiences or events. This can happen due to flawed measurement processes and inconsistent or inaccurate data labelling. Measurement bias may also be present in AI systems. Data labelling practices (the process of assigning a tag, name or description to data to provide additional context) can also be a source of bias. Labels may be assigned inaccurately, and improperly designed labelling schemes may make it impossible to be accurate in all cases.

**Ongoing fairness commitments**

Your fairness commitments do not end once the project has gone live. Unforeseen problems may emerge in the real world. Shifts in the societal, cultural, economic and technological landscapes may mean that your project does not remain fair throughout its life cycle.

It’s vital that you continue to monitor the performance of your project post-implementation, including fairness and inclusion. You should include fairness and equality clauses in contractual arrangements with any third-party suppliers. Your monitoring should include information from suppliers if aspects of your project are procured or contracted out to third-party organisations. The Local Government Association has guidance on responsibly buying AI.

You should maintain user feedback and issue reporting systems throughout the system’s life, and make these visible to users. Consider what resources you should make available throughout the life cycle of the system, to fix newly identified fairness problems and to remediate harms. You should disaggregate your investigations into this feedback to understand the impact on different groups.

**Disaggregated feedback**

Aggregated feedback – the combined feedback from all the groups on your project – may help explain technical aspects of the project’s performance. However, it’s unlikely to tell the full story.

For instance, your project may involve a chatbot which receives 95% positive feedback from users. While this statistic may seem positive on the surface, it’s critical to understand which groups of people are satisfied, and which fall into the 5% that are dissatisfied. This may reveal that the dissatisfied group aligns with a particular protected characteristic. Identifying this provides an opportunity to mitigate impacts and build a fairer and more inclusive service.

The Algorithmic Transparency Recording Standard (ATRS) provides a way to publish information about:

- fairness metrics – for example, those included in your EIA
- activities such as testing and bias mitigations

If your project involves an algorithmic tool that’s in scope of the standard, your transparency record could provide a strong platform to communicate the fairness attributes of your project.

### Recommended actions

Your team should:

- define fairness – understanding what fairness and associated risks and opportunities mean in your project, and how you might measure that across its life cycle
- understand your users – identify the groups most likely to be positively or negatively impacted by your project, and how this relates to the protected characteristics described in the Equality Act 2010
- consider which proxies might relate to the protected characteristics in your data set and be mindful and transparent about their use and purpose
- complete an EIA and consider publishing it alongside your DPIA and ATRS record (if relevant) for transparency and accountability
- include diverse views – consider the diversity of your project team and any third parties you’re contracting
- collect feedback and data throughout your project to ensure that it continues to be fair and delivers its intended benefits, as society and user groups change
- regularly update your EIA

## 3. Fairness, bias and discrimination

The white paper A pro-innovation approach to AI regulation sets out that AI systems should not undermine the legal rights of individuals or organisations, discriminate unfairly against individuals or create unfair market outcomes.

You must ensure fairness in the development and use of AI solutions to comply with legal and human rights requirements, including consumer and competition law, public and common law, and rules protecting vulnerable people. In the context of AI, fairness has many facets. It means ensuring that a system’s outputs are unprejudiced and do not amplify existing social, demographic or cultural disparities.

This includes ensuring that:

- AI systems fairly allocate resources or services to all people, across all protected characteristics
- certain subgroups are not disproportionately adversely impacted or harmed – for example, in employment-related decisions
- in the context of generative AI systems, different groups are not, for example, represented in harmful, prejudiced or offensive ways

You should understand that AI systems are designed, developed and deployed by human beings who are bound by the limitations of their contexts and biases. AI models are also trained on data which encodes present and past biases and inequalities of society. These can be present across the AI life cycle. Be aware that generative AI models are particularly vulnerable to bias because they’re trained on vast amounts of unfiltered data scraped from the internet, which is likely to contain a wide range of content reflecting historical and social biases. The wording of prompts may also inadvertently introduce bias.

A well-documented form of algorithmic bias is representational bias, which describes instances in which people are underrepresented, overrepresented or misrepresented in data sets used as training data. This form of biased input data can lead to the generation of harmful stereotypes or abusive content targeted at people from specific genders, sexual orientations and identities, ethnicities, countries of origin, or religions.

Another form of harm that can result from representational bias in the input data is performance disparities across different social groups. For example, a given system may perform more poorly on certain underrepresented dialects or skin colours. Other systems, such as AI applications that support healthcare, may provide beneficial results primarily to privileged members of society who are more heavily represented in the data.

Bias issues may be compounded when protected characteristics are considered in combination. The opacity and complexity of some AI systems can make it difficult to identify exactly where and how biases are introduced. Issues of fairness and bias may manifest when an AI system is implemented and used, even if issues were checked during system testing and validation. This may be due to a variety of reasons – from unexpected interactions by the users with software and hardware, to cultural or personal needs and specificities that were not captured earlier in the development process. For example, users may choose to ignore or only selectively pay attention to recommendations provided by an AI system, which may introduce new forms of bias.

It’s also important to consider accessibility, ensuring that equal benefits can be achieved by all and considering interactions with assistive technologies.

### Practical recommendations

- Implement bias mitigation and fairness evaluation across the entire AI project life cycle.
- Comply with human rights law, the Equality Act 2010, the Public Sector Equality Duty and the Equality and Human Rights Commission guide to using AI in public services.
- Review model outputs and decisions for bias, measuring performance and decisions for different groups of people including intersectional groups.
- Put feedback mechanisms in place to allow individuals to report unfair decisions, harmful outputs and accessibility challenges.
- Beware of instances in which the use of AI can make legal obligations to the Equality Act 2010 more difficult to uphold – for example, difficulties with making links between abstract algorithmic groupings and protected groups.
- Adopt an approach of continuous evaluation to keep pace with changing fairness considerations and societal expectations.

## 4. Societal impact

The use of data and AI is already changing how people live and work. For example, the accessibility of tools such as ChatGPT has started to reshape how we undertake daily tasks. These rapid changes raise important questions about how digital technologies are used, and how they affect society.

Societal impact refers to the effects that data and AI can have on individuals, communities, social structures and economies. This includes both positive and negative impacts.

For example, adopting chatbots in public sector call centres might reduce costs, boost productivity and allow for faster handling of cases. However, it can also lead to job losses, or create a less personal relationship between government and the public that leaves citizens feeling disempowered.

Taking care to respect other principles such as privacy and fairness can have wider societal impacts, building trust and improving education and health outcomes.

Even relatively simple technical solutions can have significant societal impact. For example, an automated form that checks eligibility for a service might unintentionally exclude people if it does not account for different living situations or types of identification. This could stop people from getting the support they need and reduce trust in public services.

### What societal impact means in practice

To understand how data and AI can impact society, you need to understand the broader social and technical context in which they are used and built.

For example, the context and mechanisms of data collection can have a significant impact on who is, and is not, represented in a data set. As a result, an entire group of people might be excluded or underrepresented. In the context of government, this could lead to poor or even discriminatory policy decisions.

Both complex supply chains and resource usage of data and AI have a significant societal impact. This includes the displacement of local communities, and food and water scarcity in already vulnerable parts of the world. You must consider what knock-on effects your project might have on communities.

Proactive public and stakeholder engagement is critical to understand the potential societal impact of a tool or system. Engaging with stakeholders can help to build trust and improve adoption of AI tools and systems.

You should consider:

- how data was collected and processed
- who technology affects and how
- how and where data or a particular technology is used
- how a data-driven system is designed and built

Data and AI tools can help improve public services and benefit society. However, they also raise societal risks that must be managed, such as:

- unfair treatment – the use of data or AI systems can lead to unequal outcomes, such as people being treated differently based on race, gender or other protected characteristics
- misinformation and disinformation – AI tools can be used to create misleading or deliberately false content, including text and images, which is then circulated online at scale; this can contribute to the spread of hate speech, in some cases causing widespread distrust and political violence
- changes to jobs – automation may reduce demand for some roles and increase the need for new skills; the increased adoption of AI tools has the potential to reshape the world of work, including work becoming less fulfilling
- changes to relationships – using technology can change the way people relate to each other, removing opportunities for care, connection and community that can combat loneliness and build trust and community cohesion
- ownership of creative work – the use of generative AI, typically trained on web-scraped data, such as original images and academic articles, raises legal questions about intellectual property and the ownership of content
- power imbalances – the information about many AI tools is not transparent or accessible; this can give more control to those who build or use them, and less to those affected, leading to distrust, disaffection and disempowerment
- adverse impacts on human rights and fundamental freedoms – irresponsibly designed or misused AI technologies can, among other things:
- harm human dignity
- damage physical, psychological and moral integrity
- undermine freedoms of expression and assembly
- infringe on the right to private and family life

**Understanding stakeholders**

To understand your project’s societal impact, identify who could be affected and how. The act of public engagement can help to build trust and improve adoption of new tools and services.

At the start of your project, you should make sure that:

- your project has a clear purpose
- there’s a clear public benefit
- you’re designing with humans in mind and in a human-centred way

Ethical use of data and AI means listening to different perspectives and checking that your tools work as intended. Otherwise, you could unintentionally exclude people or cause harm.

You should ask:

- who could be negatively or positively affected?
- do the risks outweigh the expected benefits?
- how are the risks and benefits distributed across different groups?
- what might be the long-term consequences?

To better understand the lived experiences of users, it can be helpful to use qualitative and ethnographic methods such as observations, informal conversations or interviews. Think about how different people experience services, including colleagues who will be using the tools.

Consider:

- age
- disability
- gender reassignment
- marriage and civil partnership
- pregnancy and maternity
- race
- religion or belief
- sex and sexual orientation
- income
- access to technology
- other attributes relevant to your project

To better understand the views of, or potential impacts on, wider stakeholders and the public, consider proactive stakeholder or public engagement. For a helpful overview, refer to the Alan Turing Institute’s stakeholder engagement overview or resources from Connected by Data.

You should factor in ways to empower the public and workers who may be using data and AI tools. To adopt AI safely and effectively, teams should have:

- suitable training and resources
- a working environment that considers and prioritises broader ‘human’ factors – including cultural shifts, organisational change and skill development

To learn more, refer to the guidance on a human-centred approach to scaling AI tools.

You should continually revisit user needs throughout your project. The Service Manual explains more about user needs.

**Identifying harms and benefits**

A practical way to identify the harms and benefits of a data or AI project is to bring teams and affected people and communities together to discuss:

- the intended and unintended consequences of the system
- what could go wrong
- what can be done to mitigate risks

Not all harms and potential impacts are obvious. You should factor in time during the project planning stage to run workshops, following practices such as The Model for Responsible Innovation or Consequence Scanning. The Model for Responsible Innovation is a practical tool created by the Department for Science, Innovation and Technology (DSIT) to help teams across the public sector to innovate responsibly with data and AI. You can use the model to run red teaming workshops with teams developing data-driven technology.

Horizon or risk scanning workshops can help to create an open dialogue, so team members, colleagues and external stakeholders can raise concerns and ideas. As part of this scanning, include structured reflection on the team’s perspectival limitations and stakeholder diversity to mitigate blind spots. Often, project teams do not sufficiently reflect the social and demographic characteristics of affected groups. This can limit inclusion of impacted viewpoints and reduce the ability to identify, understand and weigh risks, benefits and trade‑offs.

Positionality‑aware analysis, coupled with meaningful engagement, can surface concerns and opportunities more effectively and equitably. Adopting this reflective and inclusive approach can help to:

- identify risks before they happen
- make more informed decisions about design and use
- align projects more closely with organisational and societal values
- build systems that are safer, more trustworthy and more contextually responsive to user needs and interests

**Continuous monitoring and evaluation**

Usually, the full effect of a project or tool is not fully known during design and development. This means teams may miss risks or unintended consequences until the system is used in the real world.

You should continuously monitor for potentially harmful societal impacts, and actively address them. This includes:

- providing ways for users and other stakeholders to give feedback – such as adding a feedback form to a service or webpage, or running follow-up user research sessions
- making adjustments based on user engagement and testing – such as adapting your design or approach when you identify risks
- being transparent about decisions – keep a clear record of what was changed, why, and who was involved; refer to the Transparency section for more on this
- monitoring the system post-deployment for any unintended impacts of the system, such as factors relating to workforce engagement or public trust
- evaluate outcomes based on demographic segments, for example by checking if the tool is affecting groups in unequal ways
- think about how the introduction of a data-driven tool or approach could inadvertently embed a particular worldview
- reviewing and evaluating on a continuous basis, and when real-world conditions change – pay attention to the dynamic and changing character of the technology (for example, AI models are regularly updated) and to the shifting conditions of the real-world environments in which systems will be embedded
- considering independent evaluation – commissioning external evaluation, such as audits, can provide impartial perspectives that can help with building trust

For more guidance, refer to:

- the AI Testing and Assurance Framework for Public Sector – this covers continuous monitoring and improvement of AI systems post-deployment
- Guidance on the Impact Evaluation of AI Interventions for best practice in carrying out a robust impact evaluation of programmes and initiatives using AI systems in central government or the delivery of public services

### Recommended actions

Your team should:

- write down project objectives in non-technical terms, so that you understand the objectives before jumping to a technical solution
- for example, ‘the project seeks to [enhance public safety, reduce waiting times, improve customer experience]’
- involve diverse stakeholders in the design and testing process – undertake thorough user research and public engagement, ensuring that you include the views of those likely to be most affected by the project
- this might include running co-design workshops or focus groups
- complete an Equality Impact Assessment (EIA) – this can help to ensure that the project and its outcomes are fair and do not disadvantage protected groups
- use feedback mechanisms, such as surveys and advisory boards, to enable stakeholders to continuously shape project outcomes – this can help to reduce any negative impacts across the project life cycle
- make sure you have meaningful human control at the right stages – having human oversight of AI systems can help to maintain accountability and correct any erroneous or potentially harmful impacts
- continuously evaluate and improve the project to ensure it’s meeting user needs and its intended use, by asking:
- at the beginning of the project, are we doing the right thing?
- during the project, have we designed it well and how can we improve?
- after the project, is it still doing the thing we designed it for, and if it’s no longer serving a purpose, is there a process or decommissioning the system with minimal impact on end users?

## 5. Environmental sustainability

Environmental sustainability means thinking about the wider impact of your project on people and the planet, and being mindful about the resources you use every day. It’s important to consider this from the start, as it can influence your choices about tools, suppliers and infrastructure.

For data and AI projects, acting sustainably means:

- using only the necessary resources
- protecting natural resources and using them responsibly
- designing systems that last and are easy to maintain

Sustainability also includes social responsibility. This means supporting inclusion, fairness and human rights in how technologies are designed, manufactured, used and disposed of.

### What environmental sustainability means in practice

Data and AI can support environmental goals, such as predicting weather patterns or monitoring biodiversity levels. However, developing and training AI models, especially large language models (LLMs), requires the use of critical minerals, energy, water and computing resources.

This means that you should consider environmental impact:

- at every level in your organisation – from analysts to senior decision-makers
- across the entire life cycle of your tool or project – including when it is decommissioned or handed over to another team

The complex supply chains of data-driven technologies, and the natural resources required to build them, mean they can have a long-lasting impact on people and the planet. For example, the mining of raw materials to build computing chips and other AI infrastructure. This has a significant environmental cost and impact on the health and wellbeing of workers and affected communities.

Setting clear sustainability objectives and using greener software practices will help make sustainability a core part of your project design.

You should also consider whether there’s a reasonable trade-off between the benefits of your tool or system and its environmental impact. There may be trade-offs between different ethical principles. For example, the use of a more energy-intensive algorithm that’s also more explainable, or that brings wider benefits and value to the public. Make sure you clearly document when you’ve made decisions about trade-offs, and the governance processes you used.

### Measuring, monitoring and evaluating environmental impact

Sustainability reporting for cloud and wider digital services is an evolving area where research and development is ongoing. This means it may be challenging to identify appropriate metrics, and the reliability of reporting may differ across suppliers. The following tools and methods will provide you with a starting point.

Before you begin building a tool or system, think about:

- whether AI is the best technology or tool for the task – there may be alternatives that provide as good, or better, results and require less resource-intensive training and development
- project size and complexity – how much data will be processed, the number of end users, bandwidth and latency requirements, prompt efficiency
- software requirements – including model type
- hardware requirements – such as data centre usage or Internet of Things (IoT) devices

There are various environmental factors that you should monitor and manage across the life cycle of your project.

**Electricity consumption** Data centres use large amounts of electricity for running servers and data processing. Some even use fossil fuel-based generators due to a lack of capacity in local grids. Using electricity results in the release of greenhouse gases such as carbon dioxide (CO2), methane and nitrous oxide, which contribute to climate change.

**Water consumption** For example, data centres require significant amounts of fresh water for cooling systems and to avoid hardware failure.

**Consumption of raw materials** The mining of raw materials, for example to build computing chips and other AI infrastructure, has a significant environmental cost and impact on the health and wellbeing of workers and affected communities.

**E-waste** Electronic waste (e-waste) from discarded electrical devices contains rare earth materials such as neodymium; if not disposed of properly, these materials can contaminate soil and water, and release noxious gases into the atmosphere, posing extremely harmful risks to biodiversity, human health and the environment.

In your project, consider how the following may impact resource consumption:

- data set size – large data sets require more energy to store and process, especially when used to train AI systems, and you should also consider the impact of the resolution or bit rate of the data sets
- data type – generating or handling high-volume text (for example, training LLMs), video or image data is typically more energy-intensive than other data types because it requires more intensive computing, memory and bandwidth workloads
- data velocity – high-velocity data (such as real-time streaming) increases compute load
- architecture – using technologies like virtualisation can reduce energy consumption, hardware needs and associated resource demands by allowing data to be accessed and queried without the need for transfer or duplication; adopting modular design can help promote reuse and reduce future resource consumption
- storage – data storage has an ongoing carbon footprint, primarily in data centres, due to the continuous generation of heat and use of water and electricity to run them; establishing and running data centres also involves biodiversity loss from land clearing, droughts caused by fresh water extraction, e-waste and pollutants
- model type – multi-purpose, generative architectures typically use more resources than task-specific systems; you should always explore different options, including not using AI at all, before choosing a technical approach
- model size – LLMs and other generative AI systems generally require more energy and emit more carbon compared to running a single prediction on a trained model
- location – try to run algorithms in locations with higher uses of renewable energy to reduce your carbon footprint
- you can use electricity maps to understand the electricity usage and emissions of different regions
- you should adhere to any relevant data residency rules if selecting a server location based on energy mix
- time of day – the source of energy on the grid changes during the day; where it’s viable, you can make carrying out computationally complex processing tasks more environmentally friendly by shifting the time they take place, even by a few hours, to when energy generation is cleaner

**Selecting metrics**

You should select appropriate metrics and key performance indicators (KPIs) that can be tracked over time. There are several ways of quantifying environmental impact across the development and deployment phases of a project.

Common metrics include:

- carbon footprint (CO2-equivalent emissions)
- energy consumption (measured kilowatt-hour or kWh)
- compute efficiency (for example, FLOPs per watt – how many calculations a system can perform for every watt of power it uses)
- water consumption (measured in litres)

There are some open-source tools that can help to analyse and measure the environmental impact of a data or AI project:

- Data Carbon Ladder can provide an estimated data CO2 footprint for your project, highlighting areas to improve to minimise environmental impact – this tool is particularly useful at the project planning stage
- CodeCarbon is a software package that integrates into your Python codebase; it estimates the amount of CO2 produced by the cloud or personal computing resources used to execute the code
- ML CO2 Impact is a free machine learning emissions calculator which provides information about the raw carbon emissions produced and the approximate offset carbon emissions of a given project
- Carburacy is a carbon-aware accuracy measure for evaluating the eco-sustainability of Natural Language Processing (NLP) models
- EcoLogits is a tool that can help to track the energy consumption and environmental impacts of using generative AI models through APIs

It’s important to note that there are often trade-offs when selecting particular metrics over others, and some impacts will be harder to quantify. For example, carbon emissions may be more easily tracked but neglect a tool’s broader impact, like water usage or impact on local communities.

**Minimising environmental impact**

There’s no one-size-fits-all approach to minimising your environmental impact, but even small actions can make a big difference. Depending on your project, there are many ways to make a positive change.

If you’re handling or analysing data, you should:

- minimise the data you’re collecting and using – collect only the data necessary to meet the research or project objectives
- use data compression and aggregation to reduce storage and bandwidth requirements – for example, compressing data before transmission (using formats like GZIP or Parquet) can help to save bandwidth
- regularly review whether the data you hold to help reduce its volume – consider whether there’s any redundant, obsolete or trivial (ROT) data that can be safely deleted
- avoid re-running entire pipelines – use incremental workflows which only re-process new or changed data
- use cloud storage tiers, scaling and right-sizing instances – this can help to optimise data storage allocation by, for example, automatically moving infrequently accessed (‘cold’) data to lower-energy storage
- use narrow prompts for generative AI tools – shorter or more focused prompts typically result in less processing time and improved accuracy of responses
- use techniques such as virtualisation to reduce duplication
- design modular components for potential reuse in future projects

If you’re building AI or algorithmic tools (including using pre-trained models), you should: - consider reuse – where you can meet the requirements of your project lawfully and safely, consider reusing existing models or services (for example, open source, or models trained for previous projects) over building and retraining from scratch

- explore how you might be able to achieve comparable results using a smaller data set – for model training, evaluate whether a curated subset can achieve similar performance compared to using a full data set
- use smaller models for specific tasks – this can help to reduce cost and power consumption, making the technology easier to deploy
- use model optimisation techniques to improve performance, efficiency and accuracy – this might include quantisation (converting input values to smaller output values to reduce compute and memory requirements) or model pruning to remove unused or unnecessary parameters
- introduce early stopping rules to stop training when a model’s performance plateaus – this can prevent redundant training cycles
- find out about the environmental credentials of models – if you’re using open-source models, you can find information on environmental impact on the Hugging Face open LLM Leaderboard or EcoLogits
- if you cannot find information about a particular model, consider whether you could achieve similar results with a more transparent alternative

If you’re using a third party supplier, you should:

- include sustainability as a criteria during the supplier selection process – ask about the energy consumption and carbon footprint of the AI models and infrastructure before engaging a service
- find information about the broader ethical practices of the organisation, such as labour standards and sustainability commitments – be aware of potential greenwashing terms and practices
- ask suppliers what happens to hardware at the end of life – for example, if hardware is refurbished, donated or responsibly recycled

The Service Manual also has guidance on how to build more environmentally sustainable digital services in government.

### Recommended actions

Your team should:

- explore and evaluate alternative solutions – the latest technology or innovation isn’t always best for the job, so explore different options, including simple and low-energy options, before selecting an approach
- consider reuse of existing models – advocate for the use of open-source models where source code, data and model weights are available for community reuse, rather than using energy to retrain or build similar models
- select suitable metrics for measuring and assessing environmental impact – this can be a complex task but is vital for ensuring proper stewardship of data and AI projects
- evaluate the sustainability credentials and practices of third-party providers, including their use of renewable energy
- raise awareness about the environmental and social impact of digital technologies – share knowledge with colleagues and look for opportunities to bring sustainability into training and discussions

## 6. Societal wellbeing and public good

Societal wellbeing in the context of AI means not only ensuring that AI is developed in a way that minimises and mitigates harms, but also actively promoting ethical applications of AI that solve societal challenges and deliver good for society.

AI may be perceived as an impersonal, distant, or even alienating technology. Government engagement with academia, industry and especially the broader civil society is crucial to dispel fears and foster understanding of the potential benefits of AI technologies.

The AI regulation white paper and the AI opportunities action plan highlight the potential for AI to deliver tangible benefits to members of the public and the economy. The applications of AI in government and the potential public benefits that we can achieve using AI are wide-ranging. AI technologies can be used to improve productivity and access to services; advance the effectiveness of health interventions and diagnoses; create and deliver more personalised training; promote sustainability (by supporting the work of conservationists, for example); and even reduce existing inequalities, for example by increasing access to health services for at-risk groups. By engaging in dialogue with civil society and acting as a leading, responsible user of AI, government can help the people of the UK better embrace AI’s potential for positive change.

However, AI systems and applications may have two-sided impacts. If not used in responsible ways and with appropriate safeguards in place, AI tools may risk generating harm, entrenching inequalities or undermining democratic processes. When considering the use of an AI system, you should identify and weigh both the potential positive impacts of new technologies as well as any negative impacts or unintended consequences.

You must ensure that AI systems generate a net positive impact on stakeholders and society at large, while minimising potential harms as much as possible. If the potential negative consequences are too high, you must consider terminating the project.

Some of the elements you should consider when assessing the potential impact of AI tools are:

- justified trust: this is essential to promote the uptake and long-term adoption of technology. AI can promote justified public trust in the government as a whole if the public understands and recognises that the AI solution has been developed competently, responsibly and ethically
- public benefit: you must ensure that the AI solutions you develop and/or use represent good value for money and benefit the public. This aligns with the UK government’s ambitions to use AI to help solve societal and global challenges – as long as the AI solution is safe, lawful and compatible with other ethical principles
- harm minimisation: illustrating public benefit is an important principle when evaluating the ethics of an AI project, but it’s equally important to minimise harms
- misinformation and disinformation: both unintentionally and intentionally, AI systems can be used to generate factually incorrect information. Some AI systems may facilitate the spread of misinformation or disinformation through their ability to generate plausible but false content, or by promoting this content online with recommender systems. This risk is particularly prevalent in generative AI systems, which are typically designed to create statistically likely language patterns rather than reliable accounts of reality. The ability of large language models (LLMs) to create text that appears credible and convincing enhances the potential for false or misleading information to be believed
- sustainability: AI can potentially provide a public benefit by helping meet sustainability goals. However, it can also present risks relating to energy and resource consumption derived from both the training and deployment of some AI technologies. If you plan to use generative AI tools, consider that it’s usually less environmentally sound to train your own model if appropriate pre-trained models are available. Generative AI can be expensive to operate, so it should not be used for tasks that could be undertaken by other available technologies

In addition to the points above, you can consider the ethics guidance from the Office for National Statistics to understand and articulate the potential public goods of your project.

### Practical recommendations

- Engage with broader society – including civil society groups, underrepresented individuals, those most likely to experience harm, NGOs, academia, and more – when defining and deploying AI systems. Understanding their values, needs and priorities will help ensure your AI products deliver tangible benefits to society.
- Weigh any positive impacts of using an AI system against potential negative ones.
- Verify the information generated by AI systems to ensure it’s accurate.
- Assess the potential risks of your AI system being used to generate or spread misinformation or disinformation.
- Assess the environmental impact of training and/or deploying your AI system before commencing development. Consider whether the impact represents a reasonable trade-off between benefits and energy consumption, and whether a less energy-intensive system might be able to achieve the same or similar results. Also consider any actions you can take to make technology sustainable.
- Evaluate the environmental credentials of potential model providers and wider partner organisations – including their use of renewable energy, energy-efficient infrastructure and sustainable practices – and select low carbon emission energy grids.

## Sources

- AI Insights: Large language models (LLMs) Bias (gov.uk)
- Data and AI Ethics Framework (gov.uk)
- AI Playbook for the UK Government (gov.uk)
