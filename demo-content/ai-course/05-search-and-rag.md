---
title: Embeddings, Search and Retrieval Augmented Generation
pdf: Generative AI - 05 Search and RAG.pdf
brand: Generative and Responsible AI
disclaimer: Selected and shortened for the KnowGauge sample library. Contains public sector information licensed under the Open Government Licence v3.0 (nationalarchives.gov.uk/doc/open-government-licence/version/3), © Crown copyright. Contains text from Generative AI for Beginners, Copyright (c) Microsoft Corporation, used under the MIT License: Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions: The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
---

# Embeddings, Search and Retrieval Augmented Generation

**In this chapter:**

- Why build a search application?
- What is semantic search?
- What are Text Embeddings?
- How is the Embedding index created?
- Understanding cosine similarity
- Retrieval Augmented Generation (RAG)
- Creating a knowledge base
- Retrieval and Vector Search
- Bringing it all together
- Evaluating our application
- Use Cases for using RAG (Retrieval Augmented Generation) and vector databases
- RAG systems in practice
- Agentic RAG

## 1. Why build a search application?

Creating a search application will help you understand how to use Embeddings to search for data. You will also learn how to build a search application that can be used by students to find information quickly.

The Embedding Index contains the Embeddings for each of the YouTube transcripts up until Oct 2023. You will use the Embedding Index to build a search application for our startup. The search application returns a link to the place in the video where the answer to the question is located. This is a great way for students to find the information they need quickly.

## 2. What is semantic search?

Now you might be wondering, what is semantic search? Semantic search is a search technique that uses the semantics, or meaning, of the words in a query to return relevant results.

Here is an example of a semantic search. Let's say you were looking to buy a car, you might search for 'my dream car', semantic search understands that you are not `dreaming` about a car, but rather you are looking to buy your `ideal` car. Semantic search understands your intention and returns relevant results. The alternative is `keyword search` which would literally search for dreams about cars and often returns irrelevant results.

## 3. What are Text Embeddings?

Text embeddings are a text representation technique used in natural language processing. Text embeddings are semantic numerical representations of text. Embeddings are used to represent data in a way that is easy for a machine to understand.

```
Today we are going to learn about Azure Machine Learning.
```

We'd pass the text to the OpenAI Embedding API and it would return the following embedding consisting of 1536 numbers aka a vector. Each number in the vector represents a different aspect of the text. For brevity, here are the first 10 numbers in the vector.

```
[-0.006655829958617687, 0.0026128944009542465, 0.008792596869170666, -0.02446001023054123, -0.008540431968867779, 0.022071078419685364, -0.010703742504119873, 0.003311325330287218, -0.011632772162556648, -0.02187200076878071, ...]
```

## 4. How is the Embedding index created?

The scripts perform the following operations:

1. Using OpenAI Functions, an attempt is made to extract the speaker name from the first 3 minutes of the YouTube transcript. The speaker name for each video is stored in the Embedding Index named `embedding_index_3m.json`.
1. The transcript text is then chunked into **3 minute text segments**. The segment includes about 20 words overlapping from the next segment to ensure that the Embedding for the segment is not cut off and to provide better search context.
1. Each text segment is then passed to the OpenAI Chat API to summarize the text into 60 words. The summary is also stored in the Embedding Index `embedding_index_3m.json`.
1. Finally, the segment text is passed to the OpenAI Embedding API. The Embedding API returns a vector of 1536 numbers that represent the semantic meaning of the segment. The segment along with the OpenAI Embedding vector is stored in an Embedding Index `embedding_index_3m.json`.

### Vector Databases

However, in production, the Embedding Index would be stored in a vector database such as Azure Cognitive Search, Redis, Pinecone, Weaviate, to name but a few.

## 5. Understanding cosine similarity

We've learned about text embeddings, the next step is to learn how to use text embeddings to search for data and in particular find the most similar embeddings to a given query using cosine similarity.

### What is cosine similarity?

Cosine similarity is a measure of similarity between two vectors, you'll also hear this referred to as `nearest neighbor search`. To perform a cosine similarity search you need to *vectorize* for *query* text using the OpenAI Embedding API. Then calculate the *cosine similarity* between the query vector and each vector in the Embedding Index. Remember, the Embedding Index has a vector for each YouTube transcript text segment. Finally, sort the results by cosine similarity and the text segments with the highest cosine similarity are the most similar to the query.

From a mathematic perspective, cosine similarity measures the cosine of the angle between two vectors projected in a multidimensional space. This measurement is beneficial, because if two documents are far apart by Euclidean distance because of size, they could still have a smaller angle between them and therefore higher cosine similarity. For more information about cosine similarity equations, see Cosine similarity.

## 6. Retrieval Augmented Generation (RAG)

An LLM powered chatbot processes user prompts to generate responses. It is designed to be interactive and engages with users on a wide array of topics. However, its responses are limited to the context provided and its foundational training data. For instance, GPT-4 knowledge cutoff is September 2021, meaning, it lacks knowledge of events that have occurred after this period. In addition, the data used to train LLMs excludes confidential information such as personal notes or a company's product manual.

### How RAGs (Retrieval Augmented Generation) work

Suppose you want to deploy a chatbot that creates quizzes from your notes, you will require a connection to the knowledge base. This is where RAG comes to the rescue. RAGs operate as follows:

- **Knowledge base:** Before retrieval, these documents need to be ingested and preprocessed, typically breaking down large documents into smaller chunks, transforming them to text embedding and storing them in a database.
- **User Query:** the user asks a question
- **Retrieval:** When a user asks a question, the embedding model retrieves relevant information from our knowledge base to provide more context that will be incorporated into the prompt.
- **Augmented Generation:** the LLM enhances its response based on the data retrieved. It allows the response generated to be not only based on pre-trained data but also relevant information from the added context. The retrieved data is used to augment the LLM's responses. The LLM then returns an answer to the user's question.

RAG combines a retriever with a generator: the query is converted into a vector, matched against the document index to find relevant text chunks, and those chunks are supplied as context to an LLM, which generates the response. The retriever and generator may use different models; RAG does not require an encoder-decoder transformer.

Two approaches when implementing RAG according to the proposed paper: Retrieval-Augmented Generation for Knowledge intensive NLP (natural language processing software) Tasks are:

- **RAG-Sequence** using retrieved documents to predict the best possible answer to a user query
- **RAG-Token** using documents to generate the next token, then retrieve them to answer the user's query

### Why would you use RAGs?

- **Information richness:** ensures text responses are up to date and current. It, therefore, enhances performance on domain specific tasks by accessing the internal knowledge base.
- Reduces fabrication by utilizing **verifiable data** in the knowledge base to provide context to the user queries.
- It is **cost effective** as they are more economical compared to fine-tuning an LLM

## 7. Creating a knowledge base

Our application is based on our personal data, i.e., the Neural Network lesson from the AI for Beginners curriculum.

### Vector Databases

A vector database, unlike traditional databases, is a specialized database designed to store, manage and search embedded vectors. It stores numerical representations of documents. Breaking down data to numerical embeddings makes it easier for our AI system to understand and process the data.

Because LLMs have a limit on the number of input tokens, we split documents into chunks before embedding them. When a user asks a question, the embeddings most similar to the query identify the relevant text chunks, which are returned with the prompt. Chunking also reduces the number of tokens passed to the LLM and therefore can reduce costs.

Some popular vector databases include Azure Cosmos DB, Clarifyai, Pinecone, Chromadb, ScaNN, Qdrant and DeepLake. You can create an Azure Cosmos DB model using Azure CLI with the following command:

### From text to embeddings

Before we store our data, we will need to convert it to vector embeddings before it is stored in the database. If you are working with large documents or long texts, you can chunk them based on queries you expect. Chunking can be done at sentence level, or at a paragraph level. As chunking derives meanings from the words around them, you can add some other context to a chunk, for example, by adding the document title or including some text before or after the chunk. You can chunk the data as follows:

```
def split_text(text, max_length, min_length):
    words = text.split()
    chunks = []
    current_chunk = []

    for word in words:
        current_chunk.append(word)
        if len(' '.join(current_chunk)) < max_length and len(' '.join(current_chunk)) > min_length:
            chunks.append(' '.join(current_chunk))
            current_chunk = []

    # If the last chunk didn't reach the minimum length, add it anyway
    if current_chunk:
        chunks.append(' '.join(current_chunk))

    return chunks
```

Once chunked, we can then embed our text using different embedding models. Some models you can use include: word2vec, ada-002 by OpenAI, Azure Computer Vision and many more. Selecting a model to use will depend on the languages you're using, the type of content encoded (text/images/audio), the size of input it can encode and length of the embedding output.

An example of embedded text using OpenAI's `text-embedding-ada-002` model is:

## 8. Retrieval and Vector Search

When a user asks a question, the retriever transforms it into a vector using the query encoder, it then searches through our document search index for relevant vectors in the document that are related to the input. Once done, it converts both the input vector and document vectors into text and passes it through the LLM.

### Retrieval

Retrieval happens when the system tries to quickly find the documents from the index that satisfy the search criteria. The goal of the retriever is to get documents that will be used to provide context and ground the LLM on your data.

There are several ways to perform search within our database such as:

- **Keyword search** - used for text searches
- **Vector search** - converts documents from text to vector representations using embedding models, permitting a **semantic search** using the meaning of words. Retrieval will be done by querying the documents whose vector representations are closest to the user question.
- **Hybrid** - a combination of both keyword and vector search.

A challenge with retrieval comes in when there is no similar response to the query in the database, the system will then return the best information they can get, however, you can use tactics like set up the maximum distance for relevance or use hybrid search that combines both keywords and vector search. We will store our data into a dataframe with columns containing the chunks as well as embeddings.

### Vector Similarity

The retriever will search through the knowledge database for embeddings that are close together—the nearest neighbors—as they represent texts that are similar. In this scenario, when a user submits a query, it is first embedded and then matched with similar embeddings. The most common measurement used to compare vector similarity is cosine similarity, which is based on the angle between two vectors.

Other metrics we can use to measure similarity include Euclidean distance, which is the straight line between vector endpoints, and dot product, which measures the sum of the products of corresponding elements in two vectors.

### Search index

When doing retrieval, we will need to build a search index for our knowledge base before we perform search. An index will store our embeddings and can quickly retrieve the most similar chunks even in a large database. We can create our index locally using:

```
from sklearn.neighbors import NearestNeighbors

embeddings = flattened_df['embeddings'].to_list()

# Create the search index
nbrs = NearestNeighbors(n_neighbors=5, algorithm='ball_tree').fit(embeddings)

# To query the index, you can use the kneighbors method
distances, indices = nbrs.kneighbors(embeddings)
```

### Re-ranking

Once you have queried the database, you might need to sort the results from the most relevant. A reranking LLM utilizes Machine Learning to improve the relevance of search results by ordering them from the most relevant. Using Azure AI Search, reranking is done automatically for you using a semantic reranker. An example of how reranking works using nearest neighbours:

```
# Find the most similar documents
distances, indices = nbrs.kneighbors([query_vector])

# Print the three most similar documents with their distance to the question
for distance, index in zip(distances[0][:3], indices[0][:3]):
    print(flattened_df['chunks'].iloc[index])
    print(flattened_df['path'].iloc[index])
    print(distance)
```

## 9. Bringing it all together

The last step is adding our LLM into the mix to be able to get responses that are grounded on our data. We can implement it as follows:

## 10. Evaluating our application

### Evaluation Metrics

- Quality of responses supplied ensuring it sounds natural, fluent and human-like
- Groundedness of the data: evaluating whether the response that came from supplied docs
- Relevance: evaluating the response matches and is related to the question asked
- Fluency - whether the response makes sense grammatically

## 11. Use Cases for using RAG (Retrieval Augmented Generation) and vector databases

There are many different use cases where RAG can improve your app, such as:

- Question and Answering: grounding your company data to a chat that can be used by employees to ask questions.
- Recommendation Systems: where you can create a system that matches the most similar values e.g. movies, restaurants and many more.
- Chatbot services: you can store chat history and personalize the conversation based on the user data.
- Image search based on vector embeddings, useful when doing image recognition and anomaly detection.

## 12. RAG systems in practice

### What is RAG?

AI models are trained on static datasets, so they suffer from an inherent limitation of knowledge newness and domain-specific context. RAG framework is a powerful approach to enhancing the customisation and transparency of LLMs with the contextual relevance of AI-generated responses. RAG also complements LLMs by seamlessly integrating real-time information retrieval with their dynamic text generation capabilities.

RAG allows the underlying AI model to produce answers that are not only coherent and contextually relevant but also grounded in up-to-date, accurate information. Most importantly, because RAG retrieves new data dynamically while using it during the model inference, such as in the process of using a trained LLM to generate new text or other outputs based on a given input, this reduces the need to retrain the entire model whenever new information becomes available. As a result, the system is more adaptable, maintainable and cost effective.

RAG operates by combining user queries and documents into a shared semantic space, allowing the efficient retrieval of relevant external information through similarity matching using 3 basic principles.

**Retrieval (or R)**

The Retrieval functions by obtaining relevant information from a knowledge repository, such as data sources and documents, in response to a specific query which is usually applicable to the business processes or internal organisation data. This data is converted into numerical representations called embeddings or vector embeddings using an embedding model. Embeddings are represented as points in a multi-dimensional vector space, where similar data points are closer together to capture the semantic meaning and relationships within the data. Embeddings link the data’s semantic similarity to the user query, allowing AI models to understand and process it effectively.

**Augmentation (or A)**

Augmentation improves the input query or prompt by incorporating relevant semantic details collected from the retrieved sources to enrich the model’s understanding with additional context for the inference and generation of the output response.

**Generation (or G)**

Generation creates a more informed, contextually relevant, and precise response by utilising the generative capabilities of the model enhanced by the augmented input.

However, on top of these 3 basic principles, RAG-based systems involve additional steps while implementing effective and engaging AI-powered solutions, such as data preprocessing, vectorisation and indexing, query preprocessing, query embedding, and post-processing.

Retrieved data undergoes pre-processing, such as data tokenisation and stemming for LLMs. Data tokenisation is the process of breaking down retrieved text data into smaller, manageable units called tokens used for embeddings, and stemming, is a natural language technique used to reduce words to their base form, also known as the root form, to prepare it for the LLM.

LLMs typically have token limits, such as 35,000 tokens in GPT-4o, for the maximum number of combined input and output tokens known as context windows. This restricts the amount of text that the underlying model can process at one time. To tackle this, you need to break down significant raw text inputs into smaller, manageable pieces using a technique called chunking. Chunking is crucial for token management, semantic accuracy, context preservation for coherence, and processing efficiency.

Chunks are converted into embeddings and stored in the vector database. This enables the retrieval system to compare and retrieve relevant information quickly.

### The benefits of RAG

One of the most significant advantages of RAG is its ability to reduce hallucinations. Since traditional models operate on fixed training data, they may fabricate facts when faced with unfamiliar queries, producing fully coherent and believable responses which are factually incorrect. The RAG system improves upon this issue by grounding the LLM’s responses in authoritative knowledge sources without human annotation or intervention.

Conventional LLMs require frequent retraining to incorporate new knowledge, a process that is computationally expensive and time consuming. RAG eliminates this bottleneck by fetching relevant information on demand and allowing AI systems to process vast amounts of data without extensive retraining. This makes RAG an ideal solution for applications where information is constantly evolving, as it can seamlessly adapt to new data sources and ensure that its responses remain relevant over time, capturing real-time use cases. Cost-effective scalability is another key benefit of RAG.

RAG enables quick experimentation, benchmarking and comparison of various LLMs for your specific use case and data, eliminating the need for initial data training. This also helps avoid the expense and intricacy of pre-training or fine-tuning the LLMs while exposing them to your own context and proprietary data in a controlled environment.

RAG is particularly valuable in domain-specific applications. General-purpose LLMs often struggle to provide precise or reliable answers in specialised fields such as law, medicine, finance, and research due to their limited exposure to expert knowledge.

By enabling real-time access to domain-specific knowledge bases, RAG empowers LLMs to generate responses that align with expert insights and adhere to industry standards. This capability enhances the overall trust and reliability of LLM-based systems, which makes them more effective in complex and domain-specific environments.

RAG offers better control over the organisation’s data and knowledge that the model is exposed to. You can easily accommodate your company’s changing data policies and customers data changes. Unlearning a piece of data from a pre-trained model is expensive. With RAG, it is much easier to remove data points from the knowledge your LLM is exposed to.

### RAG System Workflow

The standard workflow for a basic RAG system has 10 steps.

**Data ingestion**

Data (structured or unstructured) is ingested using a Data pipeline. The ingested data is preprocessed to encode it as text, if required. Preprocessing steps in the data pipeline are highly dependent on the underlying data type. For instance, audio data needs a transcription pipeline to convert the audio data into text, while ingestion of PDF documents or image files requires corresponding preprocessing techniques.

**Index process**

Data is chunked and converted into embeddings. The original chunks and embeddings are then indexed and saved in a vector database. Splitting methods and the chunk size may affect the performance and context relevance, while the underlying data type drives the chunking strategy. During this step, the selection of the underlying embedding method is also crucial, as altering the chunking as well as the embedding strategy necessitates re-indexing all chunks. The embedding should be chosen for its capacity to retrieve accurate responses semantically, a decision influenced by chunk size, expected question types, content structure, and the application domain.

**Initial input (Prompt Query)**

A user provides an initial prompt + query to the system. This is the starting point for the user interaction.

The query is preprocessed, or rewritten, to include a general context specific to the user, including their previous questions and specific interactions using an LLM.

**Query embedding for relevant information**

An embedding is calculated for the rewritten query part of the initial input and is sent to a ‘search relevant information retriever component.

**Retriever and reranker**

The retriever queries knowledge sources, which are represented by the organisations’ internal documents and a database or data store saved in the form of a vector database. Relevant information for enhanced context is retrieved based on the query. Top-k similar documents are retrieved using a similarity method such as cosine similarity. Top-k then instructs the model to consider the top k most likely tokens when making a prediction, as opposed to the entire database vocabulary. Retrieved documents are re-ranked to prioritise the most relevant chunks.

**Consolidator**

The consolidator processes these chunks to overcome limitations of LLMs, such as the token limit and rate limit. Due to token limits, a reduction strategy might be used to chain prompts and extract an answer. Rate limits on online services like OpenAI can impact system latency, prompting engineers to consider trade-offs in RAG system design.

**Enriched input for LLM**

The original prompt + rewritten query is combined with the enhanced context (the relevant information retrieved in the previous step). This creates a more comprehensive input for the LLM.

**LLM processing and response generation**

The combined prompt + rewritten query + enhanced context is sent to a large language model endpoint. The LLM processes this enriched input and generates a generated text response.

**Response**

This generated text response is then presented back to the user or the originating system.

### Challenges and limitations

While RAG systems complement LLMs, they also introduce several challenges and limitations. These factors impact the RAG system’s effectiveness, efficiency, and reliability in real-world applications.

Understanding and addressing these limitations is essential for developing robust and scalable systems.

### Retrieval quality

One of the primary challenges of RAG is the quality of the retrieved knowledge. The system’s ability to fetch relevant and accurate information depends on the effectiveness of the retriever.

Poorly-indexed documents, noisy data, or weak similarity measures can lead to the retrieval of irrelevant or misleading information. If the retrieved content lacks precision, the model generates incorrect responses, despite its overall generative strengths.

### Hallucinations

Hallucinations remain a concern even in RAG-enhanced models. If the retriever returns incomplete or contradictory sources, the generative component may still fabricate details to produce a coherent response.

This issue undermines the reliability of LLM-driven responses, particularly in domains where factual accuracy is crucial, such as medicine and finance.

### Model alignment

Model alignment and bias present additional challenges. The retrieved knowledge must align with the intended use case, but existing biases in training data or indexed sources can lead to skewed or unfair outputs.

If the retriever model prioritises sources with specific perspectives, the generated responses may reinforce pre-existing biases rather than provide balanced, objective insights. Addressing these biases requires careful curation of data sources and ongoing monitoring of LLM behaviour.

### Latency and scalability

Latency and scalability present another significant limitation. RAG requires real-time information retrieval, which can cause delays in generating responses.

Querying large datasets and ranking relevant content require computational resources, which makes the system slower in comparison to LLM models alone. As the system’s external knowledge grows, maintaining efficiency without sacrificing response times becomes increasingly complex, particularly for large-scale deployments.

### Security and privacy

Security and privacy concerns can arise with RAG implementations. Since the system retrieves external knowledge dynamically, as with any other database, there is a risk of exposing sensitive or proprietary information.

If retrieval sources include unverified or malicious content, this may lead to the generation of harmful or deceptive responses. Protecting user data, ensuring secure access to knowledge bases, and minimising the risk of data leakage are crucial considerations for a safe deployment.

### Advanced RAG systems

The transition towards the latest version of RAG (also known as RAG 2.0) reflects a broader trend in LLM development, where system components become more dynamic, context-aware, and capable of integrating structured knowledge.

By incorporating fully trainable RAG systems, contextual retrieval, and Hypothetical Document Embeddings (HyDE), which is a retrieval method that uses fake documents to improve generated answers, advanced RAG methods promise to elevate the performance and reliability of AI systems.

### Multimodal RAG systems

Multimodal RAG expands traditional RAG systems by integrating multiple data types, including text, images, audio, video, and structured data.

While classic RAG systems combine text retrieval with language generation, the multimodal approach enables the LLM to generate richer and more informative responses by leveraging a diverse array of knowledge sources.

Unlike text, multimedia inputs require specialised processing techniques, such as image recognition, audio transcription, and video analysis.

During the retrieval, the system evaluates which modalities are most relevant to the query and combines information from multiple sources to construct a comprehensive response that maintains consistency and relevance.

This component offers significant opportunities for enhancing AI-driven interactions by making responses more dynamic and versatile. In practical applications, such as virtual assistants or professional tools, the system can provide multimedia-rich responses that improve accessibility and understanding.

### RAG evaluation

Evaluating RAG systems involves assessing both the retrieval and generation components separately, as well as the overall performance of the integrated system.

RAG systems present unique testing challenges. Often, there’s a lack of existing test data designed explicitly for RAG evaluation. Testing typically involves an experimental approach, with the discovery of appropriate test cases happening through 2 different methods. The generation of synthetic data enables the system to be piloted with minimal initial testing and iteratively refined based on the results. At the same time, retrieval accuracy is measured through metrics such as precision and recall. It focusses on how well the retriever identifies relevant documents from the knowledge base.

In contrast, the accuracy of the LLM can be evaluated using generation metrics such as bilingual evaluation understudy (BLEU), Recall-Oriented Understudy for Gisting Evaluation (ROUGE) or Metric for Evaluation of Translation with Explicit Ordering (METEOR), which assess the quality, coherence, and contextual relevance of the AI-generated responses based on the retrieved information.

Retrieval benchmarks such as RAGBench, CLAPNQ, and TriviaQA provide standardised datasets that help compare RAG systems across different scenarios.

These benchmarks highlight how effectively the retriever component performs in sourcing relevant data across varied query types and domains.

### Conclusion

RAG is more than just a helpful function - it empowers language models to dynamically adapt responses based on external insights to ensure domain-specific accuracy and relevance.

By dynamically retrieving information at query time, RAG complements the LLM’s capacity to provide contextually aware answers that adapt to evolving knowledge landscapes without the need for frequent retraining.

While RAG introduces its own set of challenges, such as retrieval quality, latency, model alignment, and security considerations, most of these obstacles can be effectively mitigated through careful system design and implementation.

Furthermore, the development of advanced RAG systems enables models to maintain factual accuracy, reduce hallucinations, and ensure that an AI systems’ output is aligned with recent and relevant information.

As LLMs continue to evolve, RAG systems are poised to play an essential role in delivering more grounded and trustworthy AI systems.

## 13. Agentic RAG

### What is RAG?

Retrieval Augmented Generation (RAG) is a mechanism used to make additional data available to a large language model (LLM) so that data can be incorporated into queries.

This is a very common use case in both public and private sector systems.

In brief, RAG works by slicing documents into chunks, converting those chunks into a numerical format (known as embeddings), and storing them in a special kind of database called a vector database. This vector database is optimised for high-speed similarity searches so that you can quickly find data that matches your queries.

If you wanted to query your own data, you could use those embeddings to quickly locate matching information within your vector database and then include those results in the prompt sent to the LLM.

The LLM is a natural language processing expert, but it has no knowledge apart from its training data, so providing this data in this manner allows you to use the power of the LLM to examine and analyse that information.

While this is a simple overview of RAG that does not cover all of its processes, this is how most RAG systems work in general.

### What is agentic RAG?

Agentic RAG transforms the traditional RAG process by introducing a novel degree of autonomy. This allows the artificial intelligence (AI) to plan, reflect and iterate over the data, and integrate retrieval updates until it is satisfied.

The traditional RAG is a process which will retrieve data, embed a query and send it to the LLM. An example of this would be generating a report from data it has retrieved from the vector store.

Agentic RAG, on the other hand, is an iterative, goal-driven refinement process. The agent may start with a report template and then iterate over it, populating and refining sections until it is complete.

If there are any gaps or obsolete information, agentic RAG can issue more specific and nuanced instructions to the LLM, along with the conversation history and the missing or obsolete information required. The agentic system will then incorporate the response into subsequent drafts of the report. This is a process of iterative refinement.

### How does agentic RAG work?

If we examine the above scenario which uses the report template - for example, describing trends in renewable energy - the process might take the following steps:

1) Initial Draft

The agent begins by retrieving relevant documents from the database based on an initial query which it retrieves from the template. It then generates a first draft of the report, covering key areas like market growth, technology trends, and policy impacts.

Initially, simple validation functions, which do not rely on the LLM, are executed. These ensure that mandatory fields are populated, or that certain fields are detected as specific data types such as dates or numbers, and so on. If any of these rules fail, a validation error is generated.

2) Gap Identification

As the agent reviews the draft, it notices that the section on government policy is sparse and potentially obsolete. It is able to do this because more elaborate analysis functions have been registered with the report template. The most appropriate ones for each section are selected by the LLM as it reviews the document.

3) Iterative Refinement

Recognising this gap, the agentic RAG system autonomously issues a follow-up query, now specifically targeting recent policy updates. It retrieves the latest documents and integrates this new information into the report.

4) Finalisation

The system continues this cycle, evaluating the output for each section, querying for missing or updated data, and refining the report as necessary until it is confident that the final version is complete.

### Risks

Agentic RAG systems introduce some additional, sometimes novel, risks. As with any new technology, these systems bring their own challenges. Awareness is key, and knowing how to manage and mitigate these issues is essential.

Among these risks are:

**Unintended Iterative Loops**

The autonomous, iterative process could potentially lead the system into feedback loops that reinforce errors or generate outputs that meander around the intended objective without converging.

To manage this scenario, it is important to implement robust termination criteria and monitoring mechanisms to detect when iterations are no longer improving the output. Maintaining state and passing audit history between invocations can help to prevent this by detecting unnecessary invocations.

**Complexity and Debugging Challenges**

Debugging is the process of removing errors from software processes. As agentic AI systems become more complex by integrating more powerful tools, functions, and even multi-agent scenarios, debugging becomes increasingly challenging.

In this case, it is important to design these systems with this complexity in mind. We mention in our agentic AI Insight, in a very similar scenario, that passing an audit object among all functions, tools, and agents can clarify the execution order and parameter values at each step, aiding in detailed logging and transparent debugging.

**Data Quality and Bias Issues**

Iterative retrieval can compound biases or misinformation present in the source data, leading to unreliable outputs. As the agent iterates over a section - for example, the government policy as above - it becomes vulnerable to steering the response based on the context.

In this case, extensive testing, data validation techniques, and regular updates of the knowledge base with high-quality, verified information is essential.

**LLM Risks**

If any parts of our agentic RAG system utilise an LLM to generate content, and not just to plan and route the flow of control, we are subject to the usual concerns regarding confabulation and bias.

It is also essential to implement bias detection and correction protocols as a final quality assurance arbiter. Different underlying models will have different bias profiles, so if we change the agent model, we will likely have to re-evaluate our agentic RAG system.

Testing is vital, especially as systems become more complex. This applies to agentic RAG as much as any other system. It is important to know and quantify, where possible, the limitations of any system.

In our agentic AI Insight we further discuss risks and mitigations of agentic systems in detail.

### Is agentic RAG the future?

The straightforward answer is that it is not likely we will rely solely on agentic RAG in the future. Traditional RAG systems work extremely well over a great many use cases. They are simple, fast and, as they involve a single query to a retrieval component (like a vector database or search index), they incur relatively low token costs. will continue to play a crucial role alongside agentic approaches.

Agentic RAG is a more contemplative approach involving multiple rounds of retrieval and improvement. It will take longer, it may also be harder to optimise and refine. It may be more difficult to analyse and debug, and will cost more to execute overall.

Agentic RAG is another intelligent instrument in our toolset. It solves problems that traditional RAG simply cannot. We can see from the example above that it is an extremely capable system, when used in the right areas of a system.

The challenge for system designers will come when their RAG solutions intersect both traditional and agentic types. For example, if you find yourself making your vanilla RAG system more elaborate in order to handle rare or complex queries, that might be a reason to investigate an agentic solution for those special cases.

Ultimately, the choice between traditional and agentic RAG should be driven by the specific needs of the use case, balancing speed and simplicity against depth and iterative refinement.

## Sources

- Microsoft, Generative AI for Beginners: Building a Search Applications
- Microsoft, Generative AI for Beginners: Retrieval Augmented Generation (RAG) and Vector Databases
- AI Insights: RAG Systems (gov.uk)
- AI Insights: Agentic RAG (gov.uk)
