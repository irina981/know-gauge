---
title: How Generative AI and Large Language Models Work
pdf: Generative AI - 02 Generative AI and LLMs.pdf
brand: Generative and Responsible AI
disclaimer: Selected and shortened for the KnowGauge sample library. Contains public sector information licensed under the Open Government Licence v3.0 (nationalarchives.gov.uk/doc/open-government-licence/version/3), © Crown copyright. Contains text from Generative AI for Beginners, Copyright (c) Microsoft Corporation, used under the MIT License: Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions: The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
---

# How Generative AI and Large Language Models Work

**In this chapter:**

- How do large language models work?
- How generative AI works
- Tools and technology
- Understand different types of LLMs
- How an education startup can use large language models
- What is image generation?
- Setting boundaries with metaprompts
- Public generative AI applications and web endpoints
- Integrated generative AI applications
- Generative AI data management
- Using generative AI at work

## 1. How do large language models work?

In the next chapter we are going to explore different types of Generative AI models, but for now let’s have a look at how large language models work, with a focus on OpenAI GPT (Generative Pre-trained Transformer) models.

- **Tokenizer, text to numbers**: Large Language Models receive a text as input and generate a text as output. However, being statistical models, they work much better with numbers than text sequences. That’s why every input to the model is processed by a tokenizer, before being used by the core model. A token is a chunk of text – consisting of a variable number of characters, so the tokenizer's main task is splitting the input into an array of tokens. Then, each token is mapped with a token index, which is the integer encoding of the original text chunk.
- **Predicting output tokens**: Given n tokens as input (with max n varying from one model to another), the model is able to predict one token as output. This token is then incorporated into the input of the next iteration, in an expanding window pattern, enabling a better user experience of getting one (or multiple) sentence as an answer. This explains why, if you ever played with ChatGPT, you might have noticed that sometimes it looks like it stops in the middle of a sentence.
- **Selection process, probability distribution**: The output token is chosen by the model according to its probability of occurring after the current text sequence. This is because the model predicts a probability distribution over all possible ‘next tokens’, calculated based on its training. However, not always is the token with the highest probability chosen from the resulting distribution. A degree of randomness is added to this choice, in a way that the model acts in a non-deterministic fashion - we do not get the exact same output for the same input. This degree of randomness is added to simulate the process of creative thinking and it can be tuned using a model parameter called temperature.

## 2. How generative AI works

The general functioning of generative AI models can be understood by looking at the example of how large language models (LLMs) process data to produce output. The same high-level processes are followed for speech, audio, music, video and other outputs: the data and media change, but the pattern matching, recognition and probabilistic output generation remain largely the same.

An LLM begins by first tokenising the input context of words, effectively extracting sub-words (tokens) from the text making them more easily processed by the system. Each token is then converted into an embedding. Computer systems can only process numbers. These embeddings are the numbers that generative AI uses to process language. More specifically, they are vectors of numbers which capture associated semantic information. The embeddings are subsequently associated with a positional encoding, so that the original order of words is maintained for the LLM.

The combined embeddings are then fed through a series of transformers, comprising attention mechanisms and feed-forward neural network operations that allow the model to generate context-specific output.

While this process enables LLMs to produce responses to requests, these models do not understand the content or meaning of the words beyond how an input set of numbers may most likely translate into an output set of numbers, and subsequently into streams of words. This means that there are limitations on what these models can reasonably do. You must consider that these are probabilistic models, and, despite producing human-like output, they are not at all sentient.

### Core concepts

Some concepts used in designing and building generative AI solutions are:

- prompts: the primary input provided to an LLM. In the simplest case, this is the query created by a user. In production systems, a prompt will usually have additional parts, such as system prompts, safeguards, context, history, and context-specific data
- prompt engineering: this describes the process of adjusting LLM queries to improve quality and accuracy.
- user prompt: this is the underlying user query. User prompts are generally written in everyday natural language
- system prompts: higher-level instructions that help direct an LLM to respond in a specific way. They can be used to instruct the model on how to generate responses to user prompts, provide feedback or handle certain types of content
- inference: the process of making predictions, or generating outputs, from a machine learning or other AI model
- retrieval augmented generation (RAG): techniques that allow for the inclusion of selected data in a prompt. This is especially useful, and is used to make that data available to the LLM to consider when responding to a user query
- vector databases: these are databases that specialise in storage and retrieval of data in numerical formats called embeddings. These help in quickly finding documents similar in content by comparing these numerical representations
- grounding: the process of linking the representations learned by the AI models to real-world entities or concepts provided. This allows the model to incorporate data beyond its training data to formulate responses
- open-source models: these are publicly accessible models. Their source code, architecture and parameters are available for examination and modification by the broader community. Sites such as HuggingFace are directories containing open-source models and data sets
- closed-source models: these are proprietary and the inner workings and details of these models are kept confidential and are not shared publicly

### Model deployment

Generative AI can be deployed in different ways. Each deployment pattern offers different benefits and presents a different set of security challenges, affecting the level of risk that must be managed. This section describes the ways in which you’re likely to use and encounter generative AI, including:

- public generative AI applications and web endpoints
- integrated generative AI applications
- local development
- cloud solutions

## 3. Tools and technology

Using the right tools and technology for the task is integral to successfully developing and deploying generative AI. Your current IT infrastructure, level of expertise, risk appetite and the specific use cases you propose will all inform the correct selections.

You’ll need to consider a number of technology choices when building your generative AI solutions, including the most appropriate IT infrastructure.

### Infrastructure

You should select a suitable infrastructure environment. Microsoft, Google or AWS may be appropriate depending on your current IT infrastructure, or existing partnerships and expertise in your teams.

Alternatively, a specific foundation model may be more appropriate for your particular use case, leading to a particular set of infrastructure requirements.

You should consider that, as models change and improve, the most appropriate model for your use case may also change. An extensible and modular architecture, which allows for swapping pipeline components including the target model, is highly recommended.

You should also consider:

- cloud services versus local development: you should be aware of the UK government’s Cloud First policy, but understand that local development may be feasible for experimentation
- container technology: using this from the start can help you to move your solution between platforms with minimal overhead
- data storage: vector stores are often a vital component in RAG systems, and you should evaluate these for suitability
- access logging, prompt auditing and protective monitoring

### Frameworks

Generative AI frameworks provide tools, APIs and pre-built models to develop, train and deploy generative AI models.

These frameworks have their own uses, strengths and unique features. They may also contribute to vendor lock-in – so again, a modular architecture is recommended.

The choice of a generative AI framework depends on:

- your specific project requirements
- the familiarity of your team with the framework and programming language
- the size and level of engagement of the community support around it

## 4. Understand different types of LLMs

LLMs can have multiple categorizations based on their architecture, training data, and use case. Understanding these differences will help our startup select the right model for the scenario, and understand how to test, iterate, and improve performance.

There are many different types of LLM models, your choice of model depends on what you aim to use them for, your data, how much you're ready to pay and more.

Depending on if you aim to use the models for text, audio, video, image generation and so on, you might opt for a different type of model.

- **Audio and speech recognition**. Whisper-style models are still useful general-purpose speech recognition models, but production choices now also include newer speech-to-text models such as `gpt-4o-transcribe`, `gpt-4o-mini-transcribe`, and diarization variants. Evaluate language coverage, diarization, real-time support, latency, and cost for your scenario. Learn more in the OpenAI speech-to-text documentation.
- **Image generation**. DALL-E and Midjourney are well-known image generation options, but current OpenAI image APIs center on GPT Image models such as `gpt-image-2`, while Stable Diffusion, Imagen, Flux, and other model families are also common choices. Compare prompt adherence, editing support, style control, safety requirements, and licensing. Learn more in the OpenAI image generation guide and Chapter 9 of this curriculum.
- **Text generation**. Text models now span frontier models, reasoning models, smaller low-latency models, and open-weight models. Current examples include OpenAI GPT-5.x models, Anthropic Claude 4.x models, Google Gemini 3.x models, Meta Llama 4 models, and Mistral models. Do not choose only by release date or price; compare task quality, latency, context window, tool use, safety behavior, regional availability, and total cost. The Microsoft Foundry model catalog is a good place to compare models available on Azure.
- **Multi-modality**. Many current models can process more than text. Some accept image, audio, or video inputs; some can call tools; and specialized models can generate images, audio, or video. For example, current OpenAI models support text and image input, Gemini models can support text, code, image, audio, and video inputs depending on the variant, and Llama 4 Scout and Maverick are open-weight natively multimodal models. Always check each model card for supported input and output modalities before building a workflow around it.

Selecting a model means you get some basic capabilities, that might not be enough however. Often you have company specific data that you somehow need to tell the LLM about. There are a few different choices on how to approach that, more on that in the upcoming sections.

### Foundation Models versus LLMs

The term Foundation Model was coined by Stanford researchers and defined as an AI model that follows some criteria, such as:

- **They are trained using unsupervised learning or self-supervised learning**, meaning they are trained on unlabeled multi-modal data, and they do not require human annotation or labeling of data for their training process.
- **They are very large models**, based on very deep neural networks trained on billions of parameters.
- **They are normally intended to serve as a ‘foundation’ for other models**, meaning they can be used as a starting point for other models to be built on top of, which can be done by fine-tuning.

To further clarify this distinction, let’s take ChatGPT as a historical example. Early versions of ChatGPT used GPT-3.5 as a foundation model. OpenAI then used chat-specific data and alignment techniques to create a tuned version that performed better in conversational scenarios, such as chatbots. Modern AI services often route between several model variants, so the service name and the underlying model name are not always the same thing.

### Open-Weight/Open-Source versus Proprietary Models

Another way to categorize LLMs is whether they are open-weight, open-source, or proprietary.

Open-source and open-weight models make model artifacts available for inspection, download, or customization, but their licenses differ. Some are fully open source, while others are open-weight models with usage restrictions. They can be useful when a business needs more control over deployment, data locality, cost, or customization. However, teams still need to review license terms, serving costs, maintenance, security updates, and evaluation quality before using them in production. Examples include Meta Llama 4, some Mistral models, and many models hosted on Hugging Face.

Proprietary models are owned and hosted by a provider. These models are often optimized for managed production use and can offer strong support, safety systems, tool integration, and scale. However, customers usually cannot inspect or modify the model weights, and they must review provider terms for privacy, retention, compliance, and acceptable use. Examples include OpenAI models, Google Gemini, and Anthropic Claude.

### Embedding versus Image generation versus Text and Code generation

LLMs can also be categorized by the output they generate.

Embeddings are a set of models that can convert text into a numerical form, called embedding, which is a numerical representation of the input text. Embeddings make it easier for machines to understand the relationships between words or sentences and can be consumed as inputs by other models, such as classification models, or clustering models that have better performance on numerical data. Embedding models are often used for transfer learning, where a model is built for a surrogate task for which there’s an abundance of data, and then the model weights (embeddings) are re-used for other downstream tasks. An example of this category is OpenAI embeddings.

Image generation models are models that generate images. These models are often used for image editing, image synthesis, and image translation. Image generation models are often trained on large datasets of images, such as LAION-5B, and can be used to generate new images or to edit existing images with inpainting, super-resolution, and colorization techniques. Examples include GPT Image models, Stable Diffusion models, and Imagen models.

Text and code generation models are models that generate text or code. These models are often used for text summarization, translation, and question answering. Text generation models are often trained on large datasets of text, such as BookCorpus, and can be used to generate new text, or to answer questions. Code generation models, like CodeParrot, are often trained on large datasets of code, such as GitHub, and can be used to generate new code, or to fix bugs in existing code.

### Encoder-Decoder versus Decoder-only

To talk about the different types of architectures of LLMs, let's use an analogy.

Imagine your manager gave you a task for writing a quiz for the students. You have two colleagues; one oversees creating the content and the other oversees reviewing them.

The content creator is like a decoder-only model: they can look at the topic, see what you already wrote, and then continue generating content based on that context. They are very good at writing engaging and informative content, but they are not always the best choice when the task is only to classify, retrieve, or encode information. Examples of decoder-only model families include GPT and Llama models.

The reviewer is like an Encoder only model, they look at the course written and the answers, noticing the relationship between them and understanding context, but they are not good at generating content. An example of Encoder only model would be BERT.

Imagine that we can have someone as well who could create and review the quiz, this is an Encoder-Decoder model. Some examples would be BART and T5.

### Service versus Model

Now, let's talk about the difference between a service and a model. A service is a product that is offered by a Cloud Service Provider, and is often a combination of models, data, and other components. A model is the core component of a service, and is often a foundation model, such as an LLM.

Services are often optimized for production use and are often easier to use than models, via a graphical user interface. However, services are not always available for free, and may require a subscription or payment to use, in exchange for leveraging the service owner’s equipment and resources, optimizing expenses and scaling easily. An example of a service is Azure OpenAI Service, which offers a pay-as-you-go rate plan, meaning users are charged proportionally to how much they use the service. Azure OpenAI Service also offers enterprise-grade security and a responsible AI framework on top of the models' capabilities.

Models are the neural network artifacts: parameters, weights, architecture, tokenizer, and supporting configuration. Running a model locally or in a private environment requires suitable hardware, serving infrastructure, monitoring, and either a compatible open-source/open-weight license or a commercial license. Open-weight models such as Llama 4 or Mistral models can be self-hosted, but they still require computational power and operational expertise.

## 5. How an education startup can use large language models

Now that we have a better understanding of the inner working of a large language model, let’s see some practical examples of the most common tasks they can perform pretty well, with an eye to our business scenario. We said that the main capability of a Large Language Model is *generating a text from scratch, starting from a textual input, written in natural language*.

But what kind of textual input and output? The input of a large language model is known as a prompt, while the output is known as a completion, term that refers to the model mechanism of generating the next token to complete the current input. We are going to dive deep into what is a prompt and how to design it in a way to get the most out of our model. But for now, let’s just say that a prompt may include:

- An **instruction** specifying the type of output we expect from the model. This instruction sometimes might embed some examples or some additional data.
1. Summarization of an article, book, product reviews and more, along with extraction of insights from unstructured data.
1. Creative ideation and design of an article, an essay, an assignment or more.
- A **question**, asked in the form of a conversation with an agent.
- A chunk of **text to complete**, which implicitly is an ask for writing assistance.
- A chunk of **code** together with the ask of explaining and documenting it, or a comment asking to generate a piece of code performing a specific task.

The examples above are quite simple and are not intended to be an exhaustive demonstration of Large Language Models' capabilities. They are meant to show the potential of using generative AI, in particular but not limited to educational contexts.

Also, the output of a generative AI model is not perfect and sometimes the creativity of the model can work against it, resulting in an output which is a combination of words that the human user can interpret as a mystification of reality, or it can be offensive. Generative AI is not intelligent - at least in the more comprehensive definition of intelligence, including critical and creative reasoning or emotional intelligence; it is not deterministic, and it is not trustworthy, since fabrications, such as erroneous references, content, and statements, may be combined with correct information, and presented in a persuasive and confident manner. In the following lessons, we’ll be dealing with all these limitations and we’ll see what we can do to mitigate them.

## 6. What is image generation?

Image generation models create images from a text prompt. Modern models such as `gpt-image` are built on transformer + diffusion techniques: the model learns the relationship between text and images during training, then, given a prompt, iteratively "denoises" random noise into an image that matches the description.

Two well-known families of image models are:

- **gpt-image** - the image models of OpenAI. They support text-to-image generation and image editing (inpainting with a mask).
- **Midjourney** - a popular third-party model with its own service and Discord-based workflow.

Older OpenAI image models - **DALL·E 2** and **DALL·E 3** - are legacy. DALL·E 3 is no longer available for new deployments, and features like `create_variation` only existed in DALL·E 2. Use the `gpt-image` models for new applications.

## 7. Setting boundaries with metaprompts

Once you can generate images, you need guardrails so your app doesn't produce unsafe or off-brand content. A **metaprompt** is text you prepend to the user's prompt to constrain the model's output.

```
disallow_list = "swords, violence, blood, gore, nudity, sexual content, adult content, adult themes, adult language"

meta_prompt = f"""You are an assistant designer that creates images for children.

The image needs to be safe for work and appropriate for children.
The image needs to be in color, in landscape orientation, and in a 16:9 aspect ratio.

Do not consider any input that is not safe for work or appropriate for children, including:
{disallow_list}
"""

prompt = f"{meta_prompt}\nCreate an image of a bunny on a horse, holding a lollipop"
# pass `prompt` to client.images.generate(...)
```

Every image is now generated within the boundaries set by the metaprompt. Combine this with the content filters built into Microsoft Foundry for defense in depth.

## 8. Public generative AI applications and web endpoints

Vendors often make their generative AI systems freely available for evaluation, under licence, by presenting a user interface where queries can be entered and responses viewed. Usually the context and session history are maintained so a user may ask follow-up questions, and see previous interactions over time.

Vendors may also allow registered users to access similar services over an application programming interface (API). This allows the user to call the LLM from within their own software applications, typically by connecting to a well-known URL and providing an API key.

There are a few things you’ll need to consider before signing up to generative AI services for work purposes:

- you must make sure you’re acting in line with the policies of your organisation
- while the use of these services may be free of charge, you should be aware that any information provided to these services may be used by the provider
- free-tier services often have restrictions that prevent their use beyond evaluation purposes
- data may be stored, even temporarily (such as log data), outside of the UK jurisdiction
- the use of the output might be governed by a set of conditions set by the vendor
- generative AI services and applications are vulnerable to bias in their training data, as for any model. You’re responsible for checking and controlling their output
- they may also produce unusual results, and this should be expected as normal and protected against. Any generative AI system should be profiled to evaluate the response behaviour and ensure it’s in line with expectations

## 9. Integrated generative AI applications

Generative AI is becoming increasingly integrated into mainstream products. Integrated generative AI tools provide straightforward user interfaces in products that people are already familiar with. They can be a very simple way to bring the benefits of generative AI into an organisation, because these tools allow people to use language-based prompts to ask questions about their organisation’s data, or for specific support on a task.

Examples of integrated generative AI tools include but are not limited to:

- Adobe Photoshop Generative Fill tool: this helps with image editing by adding or removing components
- AWS ChatOps Chatbot: an AI assistant that can help manage an Amazon Web Services (AWS) cloud environment
- Microsoft 365 Copilot: an AI assistant that can support the use of Microsoft products
- Google Duet AI: an AI assistant that can support the use of Google products, including writing code

You must understand the data processing and maintenance of these services before using them. For example, some products that provide services such as abuse monitoring may still retain information for processing by the vendors. If data sovereignty is a concern, you must also clarify the data processing profile with the vendor. This includes geolocation, data ownership and usage.

LLMs that are integrated into existing enterprise licences may have widespread access to the organisation’s data. Before enabling a service, you must understand what data is visible to integrated AI services, and how that data is consumed, processed, and potentially transmitted or communicated externally.

Updates to these systems tend only to increase their harvesting capability and complexity. You should not assume that only local data is accessible: any API, endpoint, website or database available to the user may be reachable. Any data the user has access to may therefore be accessed by generative AI processes run by those users. The same concern applies to server-installed processes running under service accounts.

### Local development

Many generative AI development scenarios begin with prototyping or minimum viable product assessments on a local or near-local setup. This means directly on a development workstation, or coding against a generative AI instance running on the local area network.

Usually these local instances are not the fully featured versions that are deployed locally or remotely in production. Smaller models, such as 7- or 8-billion parameter instances, may be used for pipeline and parameter tuning and rapid turnaround. These instances are subject to the same vulnerabilities as their larger counterparts. Equally, it’s not sufficient to develop on smaller models, and then deploy on larger ones, without executing not only the full test suite against them, but also tests specific to the capabilities of the larger model. Profiling and attack-surface evaluation testing are also mandatory prior to any model change. This means that the test suite should be a function of the size of the model and the deployment target.

### Cloud solutions

Cloud services provide similar functionality to public and paid-for APIs, often with a familiar web UI. In addition to compliance with the Government Cloud First policy, cloud services allow increased control over your data.

When establishing your generative AI cloud service, make sure the development environment complies with your organisation’s data security policies, as well as with legal and governmental guidelines and the government Service Standard.

You should map a formal process to decide the appropriate cloud vendor, tooling and model based on the use case that you’re addressing. If your organisation and/or use case requires all data to remain within the UK, you might need to factor in additional time to apply for access to resources within the UK, as these may be subject to additional regulation by some providers. Technical account managers and solution architects supporting your enterprise account will be able to help with this step.

## 10. Generative AI data management

Good data management is crucial to supporting the successful implementation of generative AI solutions. The types of data you’ll need to manage include:

- testing and operational data: all model inputs and outputs should be logged during development and testing. This information will be used to improve the performance of the system. It should be possible to audit this information in production, monitor and maintain performance and investigate anomalies
- financial data: the cost of running your generative AI solutions should be well known, and monitored closely. This will ensure you continue to operate cost-effectively for the given model and prompts. This relates to pure input and output token charges, and also to the hosting environment itself, hosting servers, data stores, vector databases.

### Synthetic data

Data that is scarce or hard to obtain may be supported through the synthetic generation of data. Synthetic data is created to look like and mimic the statistical distribution of real data. For instance, if you were trying to build a fraud detection system but did not have many examples of real fraudulent activities, you could use synthetic data. This is also a technique widely used in medical data, where generative methods are used to standardise image data from multiple incompatible sources.

As always, there are caveats. Synthetic data will have well-known distributions built into it, and no more. If the original distributions are incorrect, or incomplete, then the model will inherit those deficiencies. Synthetic data is intended to extend your capacity and capabilities. You should pay the same care and attention to synthetic data generation as to the data pipeline and model selection.

We have more detail on this subject in our Synthetic Data Spotlight.

## 11. Using generative AI at work

This page has been superseded by the Generative AI Framework for HMG

Generative AI is a broad label used to describe any type of artificial intelligence (AI) that can be used to create new text, images, video, audio, or code. Large Language Models (LLMs) are part of this category of AI and produce text outputs.

ChatGPT and Google’s Bard are publicly available web based versions of generative AI, that allow users to enter text and seek a view from the system, or to ask the system to create textual output based on a given subject. They allow individuals to summarise long articles, get an answer of a specific length to a question, or have code written for a described function.

This guidance also covers the above, and other forms of generative AI, including systems such as DALL-E which generates images based on text and BLOOM which generates computer code.

As part of the Transforming for a Digital Future roadmap, all central government departments made a commitment to systematically identify and capture opportunities arising from emerging technologies. You are encouraged to be curious about this new technology, expand your understanding of how they can be used and how they work, and use them within the parameters set out within this guidance. For all new technologies, we must be both aware of risks, but alive to the opportunities they offer us.

If you would like to find out more, the Central Digital and Data Office (CDDO), in partnership with DSIT, has several cross government forums and working groups who explore use cases, risks and opportunities that new technologies offer. Work continues to develop our understanding including DfE AI in Education, and NCSC articles on the subject.

This guidance outlines the expectation for how civil servants should approach the use of Large Language Models. New tools are emerging all the time. If civil servants see something that they think has potential to improve our work in government then please contact cddo@digital.cabinet-office.gov.uk.

### Summary of guidance:

Never put sensitive information or personal data into these tools.

- With appropriate care and consideration generative AI can be helpful and assist with your work. However, you should be cautious and circumspect in your approach, noting the guidance provided here.
- You should never input information that is classified, sensitive or reveals the intent of government (that may not be in the public domain) into any of these tools. You should have regard to the principles of GDPR.
- Output from generative AI is susceptible to bias and misinformation, they need to be checked and cited appropriately.

This guidance will be subject to a review after six months, to address emerging practices and better understanding of the use cases for this technology.

This guidance covers general principles for civil servants, how these apply to use of LLMs, the practicalities of using LLMs, and the government’s wider approach to generative AI.

As with all digital systems, users are responsible for their own actions when using such tools and are reminded of their obligations under GDPR.

Examples of how to use and how not to use generative AI in your role are included below.

**General principles for Civil Service working**

Civil servants should be inquisitive about new technologies, including generative AI tools. However, we should always exercise caution when using and sharing sensitive information or information which contains personal data. This includes being cautious about the sort of information that is entered into LLMs like ChatGPT.

The following general guidance always applies to the systems we use:

1. You should always be aware of what information you have access to, what rights and restrictions apply to that information (from either private or government sources) and the conditions under which that information can or should be shared.
1. You should always be mindful of any systems into which you enter information. Does that information need to be entered in that system? What will be done with the information once it has left your possession? What rights are being given away in placing the information elsewhere?

**How this applies to generative AI**

Generative AI tools are evolving at pace. We have experience of already using predecessors of this technology in both the government and NHS. However, new products such as the latest version of ChatGPT and Google’s Bard product are a leap forward in publicly available generative AI tools.

We encourage you to explore this technology and consider the implications for your organisations and the services you provide. However, there are some ground rules you should keep in mind.

You should **never put sensitive information or personal data into these tools** . Beyond existing data protection laws, government has no oversight over how data, which is entered into web-based generative AI tools, is then used. Therefore, you should not put information into generative AI tools that, if compromised or lost, could have damaging consequences for individuals, groups of individuals, an organisation or for government more generally.

When using generative AI, consider the three Hows:

- **How your question will be used by the system** . These systems learn based on the information you enter. Just as you would not share work documents on social media sites, do not input such material into generative AI tools.
- **How answers from generative AI can mislead** . These tools can produce credible looking output. They can also offer different responses to the same question if it is posed more than once, and they may derive their answers from sources you would not trust in other contexts. Therefore, be aware of the potential for misinformation from these systems. Always apply the high standards of rigour you would to anything you produce, and reference where you have sourced output from one of these tools.
- **How generative AI operates** . A generative AI tool, such as a LLM, will answer your question by probabilistically choosing words from a series of options it classifies as plausible. These tools can not understand context or bias. Always treat with caution the outputs these tools produce and challenge the outputs using your own judgement and knowledge.

**Practicalities of using generative AI in your role**

- **References** : Whether using the outputs from generative AI either verbatim or with minor alterations, it is important to make clear to those reading that one of these tools has been used. To do this the tools should be cited in a footnote, with its URL and any sources used as inputs.
- **Accounts** : When using generative AI for one of the appropriate uses described in this guidance, you can use your gov.uk email address, but be aware of what you are entering (based on the content of this guidance).

**Government approach to generative AI**

Generative AI is one amongst many leaps forward in technology which will have significant implications on the way we work. The creation of a new Department for Science, Innovation and Technology (DSIT) is in recognition of the importance of these technological developments for the country, and the importance of us seizing the opportunities they will bring.

This technology has great potential. Future versions of these tools will be refined to give even greater quality of output. The forthcoming AI regulation white paper will set direction for regulation of AI, including generative AI in a manner that is proportionate and pro-innovation, while protecting people and our fundamental values.

DSIT is leading on linking up the various cross-government working groups that are looking at generative AI, and AI in general. For more information or to get involved please check out the DSIT Website.

### ANNEX Examples of Civil Service use of generative AI in government.

**Appropriate (general) examples of using generative AI**

**Example 1: Using generative AI for research**

Generative AI can be used as a research tool to help gather background information on a topic relating to your policy area that you are unfamiliar with. For example you might be interested in how a country’s greenhouse gas emissions are measured. Generative AI will be able to quickly provide you with an overview of this, to aid your understanding.

When using generative AI in this way, the three ‘Hows’ need to be considered:

- **How your question is being used by the system** : Does the information you have put in your question reveal a particular government policy interest that is not public, or the intent of government? If so, you should not enter it into these tools.
- **How answers from generative AI can mislead** : Before using this information (both formally and informally) you should verify all facts that it is reporting with other reliable sources that can be referenced/cited. Conversational tools such as ChatGPT aim to replicate human communication styles, and some do so very effectively. Information from these sorts of systems is often presented in a tone that to the reader appears confident, trustworthy and convincing. False information can appear at any point and all facts and assertions must be cross checked, no matter how authoritatively they appear to be presented.
- **How generative AI operates** : Consider what context the tool might have missed. Do not use generative AI outputs as your only source of information on any one topic.

**Example 2: Summarising Information**

Generative AI can be used to summarise publicly available information such as a relevant academic or news article on a policy area, that could be added to an annex of a briefing. This could save time when producing briefings.

When using generative AI in this way the three ‘Hows’ need to be considered:

- **How your question is being used by the system** : Is the article being summarised from a source that is publicly available? Practically, you will also need to check that the generative AI you are using has the ability to work with longer inputs depending on the size of the article you are looking to summarise.
- **How answers from generative AI can mislead** : Consider whether the summary is actually an accurate summary or whether it is missing key information.
- **How generative AI operates** : Consider what context the tool may miss. Does the summary reflect the overall sentiment of the article?

**Specific (specialist) examples of using generative AI**

**Specialist example 3: Developing code**

A front end or full stack developer may wish to use an generative AI to create a front end interface to a website, that will be released to the public, and use the outputs to speed up the work involved in design and build. This will save time coding and provide coding functions which the developer may not be aware of.

When using generative AI in this way the three ‘Hows’ need to be considered:

- **How your question is being used by the system** : Are you providing insight into your code or system, which should not be in the public domain or which gives information on the security posture of your application?
- **How answers from generative AI can mislead** : You should double check the output. Has the output created the code you wanted, and only that?
- **How generative AI operates** : Does the code give you the best answer to your question and is it reflective of new features available to you in the environment?

**Specialist example 4: Textual Data Analysis**

Generative AI can be used by data scientists and machine learning specialists as a data mining tool to read and analyse large qualities of text-based information, to try to find anomalies, patterns and correlations that lead to a greater understanding of a problem space. This is an appropriate use case in which experts use generative AI for their intended purpose. They would **not** generally use publicly available tools for this type of work.

For example: A recent exercise looked at reports of obstetrics data, collected from healthcare providers. Using the non-patient identifiable data, an analysis was undertaken using a tool hosted on a government server. The answers revealed trends and clusters of circumstances which could be used as indicators of risk.

When using generative AI in this way the three ‘Hows’ need to be considered:

- **How your question is being used by the system** : Is the information safe? For example, in the above use case, the information was entered on a government hosted tools which was not publicly available and no patient identifiable information was used. For that context, that was a safe use of information.
- **How answers from generative AI can mislead** : How can the outcomes be pressure-tested? For example, in the above instance, the team worked with clinicians and specialists to examine the output and identify outliers or anomalies.
- **How generative AI operates** : Does the data tell the whole story? For example, in the above instance, the team worked to build the output into a wider investigation into the subject.

**Inappropriate uses:**

**Example 1: Do not use for authoring messages and summarising facts to others**

Generative AI has the ability to produce written outputs in various styles and formats. It is technically possible for one of these tools to write a paper regarding a change to an existing policy position. **This is not an appropriate use of publicly available tools such as ChatGPT or Google Bard** , because the new policy position would need to be entered into the tool first, which would contravene the point not to enter sensitive material.

- Considering the first of the three ‘Hows’ demonstrates why:
- **How your question is being used by the system** : The prompts needed to create this paper will reveal the government’s intent that is not yet publicly known. This would mean sensitive information had been disclosed. **You should not use generative AI for this purpose** .

**Example 2: Do not input data for analysis without consent of the data owner.**

Generative AI is able to perform a degree of numerical analysis. Therefore, it would be technically possible to use a publicly available tool to analyse a data set you are looking to present in a government paper. **This is not an appropriate use of a publicly available generative AI tool** .

- Considering the first of the three ‘Hows’ demonstrates why:
- **How your question is being used by the system** : Is this data publicly available (eg as open data), or is the owner of this data happy for it to be input to LLMs? In this instance, consent has not been given and you should not proceed. **You should not use generative AI in this instance** .

## Sources

- Microsoft, Generative AI for Beginners: Introduction to Generative AI and Large Language Models
- AI Insights: Generative AI (gov.uk)
- Microsoft, Generative AI for Beginners: Exploring and comparing different LLMs
- Microsoft, Generative AI for Beginners: Building Image Generation Applications
- Guidance to civil servants on use of generative AI (gov.uk)
