---
title: Choosing, Fine-Tuning and Distilling Models
pdf: Generative AI - 03 Models and Fine-Tuning.pdf
brand: Generative and Responsible AI
disclaimer: Selected and shortened for the KnowGauge sample library. Contains public sector information licensed under the Open Government Licence v3.0 (nationalarchives.gov.uk/doc/open-government-licence/version/3), © Crown copyright. Contains text from Generative AI for Beginners, Copyright (c) Microsoft Corporation, used under the MIT License: Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions: The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
---

# Choosing, Fine-Tuning and Distilling Models

**In this chapter:**

- Model selection
- How to test and iterate with different models to understand performance on Azure
- Improving LLM results
- What is fine-tuning for language models?
- When and why should we fine-tune models?
- How can we fine-tune a pre-trained model?
- What Are Small Language Models?
- How Do Small Language Models Work?
- The Distinctions between Large Language Models (LLMs) and Small Language Models (SLMs)
- Applications of Small Language Models
- What are Open Source Models?
- Benefits of Open Models
- Exploring Different Open Models
- How to Choose
- Model distillation

## 1. Model selection

There is an ever-increasing number of models available. Selecting the correct one is extremely important. Choosing a model is arguably more challenging now, when there are many competing, overlapping alternatives, than before when there were few realistic alternatives to select from.

Here are some of the things you should consider:

- data security: this is the top priority of any public sector data processing system, whether behind the firewall or not, and regardless of authorisation or privilege levels. You must ensure that systems are secure, and that data sandboxing, anonymisation, and safeguarding form part of any delivery
- data manipulation: foundation models provide an access route to data and behaviour that was previously locked down behind very specific and limited APIs. The ability to generally query models through text, images, video and other forms of output may also expose attack vectors that organisations are not familiar with. ASCII Art attacks, image-embedding attacks, many-shot or zero-shot jailbreaking, among many others, form novel, significant vulnerabilities. The cost of training many of these models, in time and monetary terms, means that traditional patching processes are not viable. Constant vigilance is required
- data selection: selecting data for training models, or to augment model behaviour, is vital. An old adage in computer science is garbage in garbage out (GIGO). If you train your model on mismatched data, or make poor data selections available to a model, you can expect a poorer quality in the responses that are output
- model selection: selecting an appropriate model is also very important. The best quality data will suffer if pushed through a model which cannot correctly ingest and extract based on that data. Models have individual strengths and weaknesses – it’s important that you know these, and evaluate and compare them to system objectives
- cost: most access to LLMs is charged by the number of tokens (effectively sub-words, as described in the How generative AI works section). This runtime cost is often overlooked during a costing and budgeting phase. Typically, there are also 2 associated charges. The first is for inbound tokens in the request, which have to be parsed and processed. The second is for outbound tokens in the response. Sending free text to the LLM can lead to uncontrolled cost. Controlling the query and caching results can help to manage and monitor the overall cost at runtime
- open-source versus closed-source models (training data, code and weights): if openness is important to your solution, you should consider whether all aspects of the model – including training data, neural network coding and model weights – should be available as open source

## 2. How to test and iterate with different models to understand performance on Azure

Once our team has explored the current LLMs landscape and identified some good candidates for their scenarios, the next step is testing them on their data and on their workload. This is an iterative process, done by experiments and measures.

Microsoft Foundry, formerly Azure AI Studio/Azure AI Foundry, is a unified Azure platform for building AI apps and agents. It helps developers manage the lifecycle from experimentation and evaluation to deployment, monitoring, and governance. The model catalog in Microsoft Foundry enables the user to:

- Find the foundation model of interest in the catalog, including models sold by Azure and models from partners and community providers. Users can filter by task, provider, license, deployment option, or name.
- Review the model card, including a detailed description of intended use and training data, code samples and evaluation results on the internal evaluations library.
- Compare benchmarks across models and datasets available in the industry to assess which one meets the business scenario, through the Model Benchmarks pane.
- Fine-tune supported models on custom training data to improve model performance in a specific workload, leveraging the experimentation and tracking capabilities of Microsoft Foundry.
- Deploy the original pre-trained model or the fine-tuned version to a remote real-time inference endpoint, using managed compute or serverless deployment options, to enable applications to consume it.

[!NOTE] Not all models in the catalog are currently available for fine-tuning and/or pay-as-you-go deployment. Check the model card for details on the model's capabilities and limitations.

## 3. Improving LLM results

We’ve explored with our startup team different kinds of LLMs and a cloud platform (Microsoft Foundry) that enables us to compare different models, evaluate them on test data, improve performance, and deploy them on inference endpoints.

But when shall they consider fine-tuning a model rather than using a pre-trained one? Are there other approaches to improve model performance on specific workloads?

There are several approaches a business can use to get the results they need from an LLM. You can select different types of models with different degrees of training when deploying an LLM in production, with different levels of complexity, cost, and quality. Here are some different approaches:

- **Prompt engineering with context**. The idea is to provide enough context when you prompt to ensure you get the responses you need.
- **Retrieval Augmented Generation, RAG**. Your data might exist in a database or web endpoint for example, to ensure this data, or a subset of it, is included at the time of prompting, you can fetch the relevant data and make that part of the user's prompt.
- **Fine-tuned model**. Here, you trained the model further on your own data which led to the model being more exact and responsive to your needs but might be costly.

Img source: Four Ways that Enterprises Deploy LLMs | Fiddler AI Blog

### Prompt Engineering with Context

Pre-trained LLMs work very well on generalized natural language tasks, even by calling them with a short prompt, like a sentence to complete or a question – the so-called “zero-shot” learning.

However, the more the user can frame their query, with a detailed request and examples – the Context – the more accurate and closest to user’s expectations the answer will be. In this case, we talk about “one-shot” learning if the prompt includes only one example and “few shot learning” if it includes multiple examples. Prompt engineering with context is the most cost-effective approach to kick-off with.

### Retrieval Augmented Generation (RAG)

LLMs have the limitation that they can use only the data that has been used during their training to generate an answer. This means that they don’t know anything about the facts that happened after their training process, and they cannot access non-public information (like company data). This can be overcome through RAG, a technique that augments prompt with external data in the form of chunks of documents, considering prompt length limits. This is supported by Vector database tools (like Azure Vector Search) that retrieve the useful chunks from varied pre-defined data sources and add them to the prompt Context.

This technique is very helpful when a business doesn’t have enough data, enough time, or resources to fine-tune an LLM, but still wishes to improve performance on a specific workload and reduce risks of hallucinated, outdated, or unsupported answers.

### Fine-tuned model

Fine-tuning is a process that leverages transfer learning to ‘adapt’ the model to a downstream task or to solve a specific problem. Differently from few-shot learning and RAG, it results in a new model being generated, with updated weights and biases. It requires a set of training examples consisting of a single input (the prompt) and its associated output (the completion). This would be the preferred approach if:

- **Using smaller task-specific models**. A business would like to fine-tune a smaller model for a narrow task rather than repeatedly prompt a larger frontier model, resulting in a more cost-effective and faster solution.
- **Considering latency**. Latency is important for a specific use-case, so it’s not possible to use very long prompts or the number of examples that should be learned from the model doesn’t fit with the prompt length limit.
- **Adapting stable behavior**. A business has many high-quality examples and wants the model to consistently follow a task pattern, output format, tone, or domain-specific style. If the main problem is fresh facts or private knowledge that changes often, use RAG instead of relying on fine-tuning alone.

### Trained model

Training an LLM from scratch is without a doubt the most difficult and the most complex approach to adopt, requiring massive amounts of data, skilled resources, and appropriate computational power. This option should be considered only in a scenario where a business has a domain-specific use case and a large amount of domain-centric data.

## 4. What is fine-tuning for language models?

By definition, large language models are *pre-trained* on large quantities of text sourced from diverse sources including the internet.

A popular prompt-engineering technique involves giving the model more guidance on what is expected in the response either by providing *instructions* (explicit guidance) or *giving it a few examples* (implicit guidance). This is referred to as *few-shot learning* but it has two limitations:

- Model token limits can restrict the number of examples you can give, and limit the effectiveness.
- Model token costs can make it expensive to add examples to every prompt, and limit flexibility.

Fine-tuning is a common practice in machine learning systems where we take a pre-trained model and retrain it with new data to improve its performance on a specific task. In the context of language models, we can fine-tune the pre-trained model *with a curated set of examples for a given task or application domain* to create a **custom model** that may be more accurate and relevant for that specific task or domain. A side-benefit of fine-tuning is that it can also reduce the number of examples needed for few-shot learning - reducing token usage and related costs.

## 5. When and why should we fine-tune models?

In *this* context, when we talk about fine-tuning, we are referring to **supervised** fine-tuning where the retraining is done by **adding new data** that was not part of the original training dataset. This is different from an unsupervised fine-tuning approach where the model is retrained on the original data, but with different hyperparameters.

The key thing to remember is that fine-tuning is an advanced technique that requires a certain level of expertise to get the desired results. If done incorrectly, it may not provide the expected improvements, and may even degrade the performance of the model for your targeted domain.

So, before you learn "how" to fine-tune language models, you need to know "why" you should take this route, and "when" to start the process of fine-tuning. Start by asking yourself these questions:

- **Use Case**: What is your *use case* for fine-tuning? What aspect of the current pre-trained model do you want to improve upon?
- **Alternatives**: Have you tried *other techniques* to achieve the desired outcomes? Use them to create a baseline for comparison.
- Prompt engineering: Try techniques like few-shot prompting with examples of relevant prompt responses. Evaluate the quality of responses.
- Retrieval Augmented Generation: Try augmenting prompts with query results retrieved by searching your data. Evaluate the quality of responses.
- **Costs**: Have you identified the costs for fine-tuning?
- Tunability - is the pre-trained model available for fine-tuning?
- Effort - for preparing training data, evaluating & refining model.
- Compute - for running fine-tuning jobs, and deploying fine-tuned model
- Data - access to sufficient quality examples for fine-tuning impact
- **Benefits**: Have you confirmed the benefits for fine-tuning?
- Quality - did fine-tuned model outperform the baseline?
- Cost - does it reduce token usage by simplifying prompts?
- Extensibility - can you repurpose the base model for new domains?

By answering these questions, you should be able to decide if fine-tuning is the right approach for your use case. Ideally, the approach is valid only if the benefits outweigh the costs. Once you decide to proceed, it's time to think about *how* you can fine tune the pre-trained model.

Want to get more insights on the decision-making process? Watch To fine-tune or not to fine-tune

## 6. How can we fine-tune a pre-trained model?

To fine-tune a pre-trained model, you need to have:

- a pre-trained model to fine-tune
- a dataset to use for fine-tuning
- a training environment to run the fine-tuning job
- a hosting environment to deploy fine-tuned model

## 7. What Are Small Language Models?

A Small Language Model (SLM) represents a scaled-down variant of a large language model (LLM), leveraging many of the architectural principles and techniques of LLMs, while exhibiting a significantly reduced computational footprint.

SLMs are a subset of language models designed to generate human-like text. Unlike their larger counterparts, such as GPT-4, SLMs are more compact and efficient, making them ideal for applications where computational resources are limited. Despite their smaller size, they can still perform a variety of tasks. Typically, SLMs are constructed by compressing or distilling LLMs, aiming to retain a substantial portion of the original model's functionality and linguistic capabilities. This reduction in model size decreases the overall complexity, making SLMs more efficient in terms of both memory usage and computational requirements. Despite these optimizations, SLMs can still perform a wide range of natural language processing (NLP) tasks:

- Text Generation: Creating coherent and contextually relevant sentences or paragraphs.
- Text Completion: Predicting and completing sentences based on a given prompt.
- Translation: Converting text from one language to another.
- Summarization: Condensing long pieces of text into shorter, more digestible summaries.

Albeit with some trade-offs in performance or depth of understanding compared to their larger counterparts.

## 8. How Do Small Language Models Work?

SLMs are trained on vast amounts of text data. During training, they learn the patterns and structures of language, enabling them to generate text that is both grammatically correct and contextually appropriate. The training process involves:

- Data Collection: Gathering large datasets of text from various sources.
- Preprocessing: Cleaning and organizing the data to make it suitable for training.
- Training: Using machine learning algorithms to teach the model how to understand and generate text.
- Fine-Tuning: Adjusting the model to improve its performance on specific tasks.

The development of SLMs aligns with the increasing need for models that can be deployed in resource-constrained environments, such as mobile devices or edge computing platforms, where full-scale LLMs may be impractical due to their heavy resource demands. By focusing on efficiency, SLMs balance performance with accessibility, enabling broader application across various domains.

## 9. The Distinctions between Large Language Models (LLMs) and Small Language Models (SLMs)

Both LLMs and SLMs are built upon foundational principles of probabilistic machine learning, following similar approaches in their architectural design, training methodologies, data generation processes, and model evaluation techniques. However, several key factors differentiate these two types of models.

## 10. Applications of Small Language Models

SLMs have a wide range of applications, including:

- Chatbots: Providing customer support and engaging with users in a conversational manner.
- Content Creation: Assisting writers by generating ideas or even drafting entire articles.
- Education: Helping students with writing assignments or learning new languages.
- Accessibility: Creating tools for individuals with disabilities, such as text-to-speech systems.

**Size**

A primary distinction between LLMs and SLMs lies in the scale of the models. LLMs, such as ChatGPT (GPT-4), can comprise an estimated 1.76 trillion parameters, while open-source SLMs like Mistral 7B are designed with significantly fewer parameters—approximately 7 billion. This disparity is primarily due to differences in model architecture and training processes. For instance, ChatGPT employs a self-attention mechanism within an encoder-decoder framework, whereas Mistral 7B uses sliding window attention, which enables more efficient training within a decoder-only model. This architectural variance has profound implications for the complexity and performance of these models.

**Comprehension**

SLMs are typically optimized for performance within specific domains, making them highly specialized but potentially limited in their ability to provide broad contextual understanding across multiple fields of knowledge. In contrast, LLMs aim to simulate human-like intelligence on a more comprehensive level. Trained on vast, diverse datasets, LLMs are designed to perform well across a variety of domains, offering greater versatility and adaptability. Consequently, LLMs are more suitable for a wider range of downstream tasks, such as natural language processing and programming.

**Computing**

The training and deployment of LLMs are resource-intensive processes, often requiring significant computational infrastructure, including large-scale GPU clusters. For example, training a model like ChatGPT from scratch may necessitate thousands of GPUs over extended periods. In contrast, SLMs, with their smaller parameter counts, are more accessible in terms of computational resources. Models like Mistral 7B can be trained and run on local machines equipped with moderate GPU capabilities, although training still demands several hours across multiple GPUs.

**Bias**

Bias is a known issue in LLMs, primarily due to the nature of the training data. These models often rely on raw, openly available data from the internet, which may underrepresent or misrepresent certain groups, introduce erroneous labeling, or reflect linguistic biases influenced by dialect, geographic variations, and grammatical rules. Additionally, the complexity of LLM architectures can inadvertently exacerbate bias, which may go unnoticed without careful fine-tuning. On the other hand, SLMs, being trained on more constrained, domain-specific datasets, are inherently less susceptible to such biases, though they are not immune to them.

**Inference**

The reduced size of SLMs affords them a significant advantage in terms of inference speed, allowing them to generate outputs efficiently on local hardware without the need for extensive parallel processing. In contrast, LLMs, due to their size and complexity, often require substantial parallel computational resources to achieve acceptable inference times. The presence of multiple concurrent users further slows down LLMs' response times, especially when deployed at scale.

In summary, while both LLMs and SLMs share a foundational basis in machine learning, they differ significantly in terms of model size, resource requirements, contextual understanding, susceptibility to bias, and inference speed. These distinctions reflect their respective suitability for different use cases, with LLMs being more versatile but resource-heavy, and SLMs offering more domain-specific efficiency with reduced computational demands.

## 11. What are Open Source Models?

Open source software has played a crucial role in the growth of technology across various fields. The Open Source Initiative (OSI) has defined 10 criteria for software to be classified as open source. The source code must be openly shared under a license approved by the OSI.

While the development of LLMs has similar elements to developing software, the process is not exactly the same. This has brought much discussion in the community on the definition of open source in the context of LLMs. For a model to be aligned with the traditional definition of open source the following information should be publicly available:

- Datasets used to train the model.
- Full model weights as a part of the training.
- The evaluation code.
- The fine-tuning code.
- Full model weights and training metrics.

There are currently only a few models that match this criteria. The OLMo model created by Allen Institute for Artificial Intelligence (AllenAI) is one that fits this category.

## 12. Benefits of Open Models

**Highly Customizable** - Since open models are released with detailed training information, researchers and developers can modify the model's internals. This enables the creation of highly specialized models that are fine-tuned for a specific task or area of study. Some examples of this are code generation, mathematical operations and biology.

**Cost** - The cost per token for using and deploying these models is lower than that of proprietary models. When building Generative AI applications, looking at performance vs price when working with these models on your use case should be done.

**Flexibility** - Working with open models enables you to be flexible in terms of using different models or combining them. An example of this is the HuggingChat Assistants where a user can select the model being used directly in the user interface:

## 13. Exploring Different Open Models

### Llama 2

LLama2, developed by Meta is an open model that is optimized for chat based applications. This is due to its fine-tuning method, which included a large amount of dialogue and human feedback. With this method, the model produces more results that are aligned to human expectation which provides a better user experience.

Some examples of fine-tuned versions of Llama include Japanese Llama, which specializes in Japanese and Llama Pro, which is an enhanced version of the base model.

### Mistral

Mistral is an open model with a strong focus of high performance and efficiency. It uses the Mixture-of-Experts approach which combines a group of specialized expert models into one system where depending on the input, certain models are selected to be used. This makes the computation more effective as models are only addressing the inputs they are specialized in.

Some examples of fine-tuned versions of Mistral include BioMistral, which is focused on the medical domain and OpenMath Mistral, which performs mathematical computation.

### Falcon

Falcon is an LLM created by the Technology Innovation Institute (**TII**). The Falcon-40B was trained on 40 billion parameters which has been shown to perform better than GPT-3 with less compute budget. This is due to its use of the FlashAttention algorithm and multiquery attention that enables it to cut down on the memory requirements at inference time. With this reduced inference time, the Falcon-40B is suitable for chat applications.

Some examples of fine-tuned versions of Falcon are the OpenAssistant, an assistant built on open models and GPT4ALL, which delivers higher performance than the base model.

## 14. How to Choose

There is no one answer for choosing an open model. A good place to start is by using the Microsoft Foundry model catalog's filter by task feature. This will help you understand what types of tasks the model has been trained for. Hugging Face also maintains an LLM Leaderboard which shows you the best performing models based on certain metrics.

When looking to compare LLMs across the different types, Artificial Analysis is another great resource:

If working on a specific use case, searching for fine-tuned versions that are focused on the same area can be effective. Experimenting with multiple open models to see how they perform according to your and your users' expectations is another good practice

## 15. Model distillation

### Core distillation techniques

Distillation methods vary in their approach to transferring knowledge from teacher to student, with each technique suited to different application needs.

Teams commonly use 4 practical methods to balance model fidelity and computational cost to fit their particular use case. These are:

**Method 1: response-based distillation**

This method trains student models to reproduce the teacher’s output probability distributions (which are known as logits or soft targets) instead of the discrete, hard ground-truth labels. This widely-used method can capture subtle class relationships and uncertainty patterns that are overlooked by discrete labels.

The logits contain rich information about inter-class relationships and uncertainties that are lost when using one-hot encoded ground truth labels.

This approach works best when the teacher’s outputs have a wide distribution of probabilities, rather than high-confidence narrow probability outputs, as a broad distribution provides more information for the student to learn from.

**Method 2: feature-based distillation**

Instead of focusing on the final outputs, this method trains the student to reproduce the intermediate activations or hidden representations of the teacher model. This approach is beneficial when applications demand higher behavioural fidelity. By aligning the internal feature maps, attention patterns, or other intermediate states, feature-based distillation ensures that the student not only replicates the final prediction but also learns the underlying reasoning process.

This method can be especially effective in use cases where the hidden layers capture different levels of detail, such as with computer vision tasks where different layers might represent different levels of abstraction.

**Method 3: self-distillation**

This method involves the teacher model’s later saved checkpoints supervising earlier saved checkpoints. This eliminates the need for a separate teacher model by using later-training checkpoints or deeper network layers of a trained model as mentors for earlier ones. This method streamlines iterative experimentation and can improve model performance without additional computational overhead, as no external model is required in the distillation process.

**Method 4: chain-of-thought distillation**

This method teaches the student model by exposing the teacher’s reasoning steps. Chain-of-thought distillation has gained traction for reasoning-intensive tasks as student models learn from the rationale expressed in natural language by the teacher model, and absorb problem-solving and logical progression rather than simply replicating final answers.

This approach can be effective for mathematical reasoning, logical inference, and multi-step problem solving.

### Key benefits of model distillation

Model distillation methods can introduce a number of key benefits regardless of your use case. These are:

**Financial and environmental cost**

It’s possible to achieve significant cost reductions through knowledge distillation, with distilled models typically consuming 80% to 95% fewer compute resources than large frontier models. Energy consumption can be lower by an order of magnitude, which helps to meet sustainability mandates and carbon reduction targets while also reducing cooling infrastructure requirements.

**Privacy and security**

Distilled models can be kept on-premises, which supports security requirements by keeping sensitive data within a controlled infrastructure. It is also possible to distill from locally-hosted teacher models, which take advantage of advanced model capabilities while ensuring that classified information never leaves secure networks.

**Ownership and resilience**

Distilled models provide independence from external LLM providers, which reduces dependency risks and ensures service continuity during outages or vendor disruptions. Critical artificial intelligence (AI) services can be maintained using commodity hardware in distributed data centres to support disaster recovery requirements.

**Flexibility**

Model distillation enables smaller organisations to deploy sophisticated LLMs without excessive model budgets or infrastructure. A single distillation effort can produce specialised models for multiple use cases, from regulatory compliance to citizen communication.

### Use cases for model distillation

Model distillation transforms broad teacher models into specialised students that excel at narrow domain-specific tasks, as shown in the following use cases.

**Automated chat support**

Automated chat support represents one of the most successful distillation applications. As an example, a company could distill models with state-of-the-art conversational abilities into much lower parameter models, such as Llama 2 7B, and still retain the ability to handle 80% of customer inquiries.

These distilled models can maintain consistent domain-specific expertise while serving thousands of simultaneous conversations at sub-second response times. This dramatically reduces support costs while improving customer satisfaction.

**Real-time content filtering**

In this use case, distilled models detect harmful content, spam, or policy violations at a scale required by social platforms. Teacher models provide a nuanced understanding of context and intent, while distilled students deliver the millisecond classifications needed for live content streams which protect users without introducing latency.

**Regulatory document analysis**

Here, distilled models specialised in regulatory-specific terminology can extract key information from contracts, compliance reports and regulatory filtering. These models understand domain-specific language patterns while processing sensitive documents entirely within secure infrastructure, which meets strict governance requirements.

**Clinical decision support**

In this example, medical knowledge is distilled into specialised models that assist healthcare providers with diagnosis suggestions and treatment recommendations. These models understand medical terminology and protocols while meeting security and privacy requirements through on-premise deployments, which enables AI-powered healthcare without compromising patient privacy.

### The limitations of knowledge distillation

While knowledge distillation is a powerful tool for creating computationally efficient models, it comes with limitations such as:

**Task breadth**

The student’s performance is inherently limited by the scope of the teacher’s behaviour it encounters during training. When the deployment task involves diverse topics, discourse styles or reasoning formats, it becomes increasingly unlikely that the training data covers all the necessary edge cases it may experience operationally.

**Domain transferability**

Domain-specific characteristics can also limit a distilled model’s utility. For example, a student distilled from a teacher specialised in biomedical language may inherit both domain-specific terminology and safety filters tuned to that field, making it well suited to hospital deployment on modest hardware. However, the same model is likely to perform poorly on tasks in unrelated fields, such as software engineering, because relevant abstractions and knowledge never appeared in its distillation corpus.

**Shallow imitation**

Attempts to imitate open-domain proprietary models illustrate the opposite challenge to domain transferability. Training on broad, domain-agnostic data often produces models that generate plausible-sounding responses across a range of topics, but lack the precision required for expert-level performance in any specific area.

Because of these limitations, the practical value of distillation is most significant in settings with narrow, well-defined vocabularies, stable task boundaries and precise compliance requirements. In contrast, broader-use assistants that aim to cover a wide range of topics still depend on the full scale and diversity of their teacher models.

### Choosing your models

When selecting your models, there are various approaches to consider. These include the 3 main types of teacher models:

**Type 1: proprietary teacher models**

Examples such as GPT-4, Claude, and Gemini offer state-of-the-art performance through API access, and excel at generating high-quality rationales for complex tasks. However, they incur per-token costs and can raise data privacy concerns if prompts are processed externally.

**Type 2: open-source teacher models**

Examples such as Llama 3 and Mistral provide greater control and privacy by running on your infrastructure. They offer unrestricted access to internal representations, which enables more sophisticated distillation techniques for organisations with strict data governance requirements.

**Type 3: hybrid approaches**

This option balances quality with cost by using proprietary models for initial knowledge extraction and open-source models for iterative refinement.

For selecting a student model, parameter count is a primary driver. Models in the 1 billion to 7 billion range currently offer the best trade-off between performance and efficiency. Sub-billion models may suffice for simple tasks, while models exceeding 13 billion tend to undermine the goal of distillation by reintroducing high inference costs.

Popular student model families currently include Llama 2 7B for general tasks, Mistral 7B for instruction following, and Phi-3 Mini for resource-constrained environments. These provide a strong baseline performance that accelerates fine-tuning.

You should also consider deployment constraints. Single GPU deployments favour models with 7 billion or below, while CPU-only interfaces require sub-billion parameters, and mobile deployments need highly-optimised architectures.

### Implementation guide

Here are some of the key steps involved with distilling knowledge from a teacher to a student model:

### Phase 1: knowledge extraction from teacher model

1. Define your domain boundaries by establishing a clear capability statement that captures the specific domain and behaviours you need to inherit. Whether it’s medical triage, contract classification, or step-by-step reasoning, clear boundaries ensure focused knowledge extraction.
1. Build your seed dataset by assembling a large number of high quality prompts that mirror real user data. For this, we recommend between 2,000 to 5,000 prompts. This seed corpus should cover the domain’s major sub-tasks and include diverse prompt styles, complexity levels, and edge cases that represent actual usage patterns.
1. Extract teacher knowledge by running your seed corpus through your chosen teacher model using chain-of-thought prompts that elicit both answers and reasoning. Capture every available signal, including final outputs, reasoning traces, confidence scores, and hidden states when accessible.
1. Finally, review a random sample of around 10% of these examples to verify the quality, tone, and factual accuracy before scaling up.

### Phase 2: knowledge transfer to student model

1. Begin data preparation and formatting by converting the teacher outputs into a clean format, with one field for prompts and one for targets. Create a validation split of 10% to 20%, and tokenise everything with the student model’s vocabulary to ensure compatibility across different training environments.
1. Start training and monitoring by loading the chosen student model and configuring its hyperparameters with a modest learning rate and early stopping on validation loss. Using modern training frameworks such as HuggingFace will handle most technical details automatically so that you can focus on monitoring and evaluation assessments.
1. Implement the iterative refinement process by deploying the trained student model and testing it on new examples to identify failure modes. Collect additional teacher examples which target weak areas, then retrain the student with this augmented dataset. Plan for 2 or 3 cycles to close remaining accuracy gaps while maintaining the model’s compact size.

By following these steps, your resulting specialised model will typically achieve between 80% to 95% of teacher performance while being between 5 to 10 times faster and significantly more cost-effective for production deployment.

### Conclusion

Knowledge distillation offers a pragmatic route to achieving sovereign and sustainable AI in the public sector. It delivers near-frontier language capabilities on existing hardware, significantly reduces inference costs and carbon emissions, and ensures that sensitive data remains within secure boundaries.

Knowledge distillation does add an additional step to the machine learning workflow, as you have to train the student model and update it as policies or datasets change. Rigorous bias and quality testing are also essential to prevent the compressed model from amplifying the teacher’s flaws.

However, when the use case starts with a narrow, well-defined task and results are carefully measured, the savings usually outweigh these caveats within a few weeks of production use.

## Sources

- AI Insights: Generative AI (gov.uk)
- Microsoft, Generative AI for Beginners: Exploring and comparing different LLMs
- Microsoft, Generative AI for Beginners: Fine-Tuning Your LLM
- Microsoft, Generative AI for Beginners: Introduction to Small Language Models for Generative AI for Beginners
- Microsoft, Generative AI for Beginners: Introduction
- AI Insights: Model Distillation (gov.uk)
