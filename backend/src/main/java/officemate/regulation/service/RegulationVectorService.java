package officemate.regulation.service;

import officemate.regulation.entity.RegulationCategory;
import officemate.regulation.entity.RegulationDocument;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

// 규정 문서를 PGvector 에 넣고 찾는 일을 맡는다. 적재 순서: Reader -> Splitter -> VectorStore.add()
@Service
public class RegulationVectorService {

    // 메타데이터 키. 적재할 때 넣어 두어야 검색 필터와 문서 단위 삭제에 쓸 수 있다.
    public static final String DOCUMENT_ID_KEY = "documentId";
    public static final String FILE_NAME_KEY = "fileName";
    public static final String CATEGORY_KEY = "category";

    private static final int MIN_CHUNK_SIZE_CHARS = 100;
    private static final int MIN_CHUNK_LENGTH_TO_EMBED = 5;
    private static final int MAX_NUM_CHUNKS = 10000;

    private final VectorStore vectorStore;
    private final int chunkSize;
    private final int searchTopK;

    public RegulationVectorService(VectorStore vectorStore,
                                   @Value("${regulation.chunk-size:500}") int chunkSize,
                                   @Value("${regulation.search-top-k:4}") int searchTopK) {
        this.vectorStore = vectorStore;
        this.chunkSize = chunkSize;
        this.searchTopK = searchTopK;
    }

    // 문서 내용을 읽어 잘게 자른 뒤 저장한다. 저장한 조각(청크) 수를 돌려준다.
    // add() 안에서 임베딩(글을 숫자 묶음으로 바꾸기)과 저장이 함께 일어난다.
    public int ingest(RegulationDocument document, Resource file) {
        TextReader reader = new TextReader(file);
        reader.getCustomMetadata().putAll(Map.of(
                DOCUMENT_ID_KEY, document.getId(),
                FILE_NAME_KEY, document.getFileName(),
                CATEGORY_KEY, document.getCategory().name()
        ));

        List<Document> chunks = split(reader.get());
        vectorStore.add(chunks);
        return chunks.size();
    }

    // 질문과 뜻이 가까운 조각을 가까운 순으로 찾는다.
    // 분류를 주면 적재할 때 붙인 메타데이터로 그 분류의 문서만 걸러 찾는다.
    public List<Document> search(String question, RegulationCategory category) {
        SearchRequest.Builder request = SearchRequest.builder()
                .query(question)
                .topK(searchTopK);
        if (category != null) {
            request.filterExpression(new FilterExpressionBuilder().eq(CATEGORY_KEY, category.name()).build());
        }
        return vectorStore.similaritySearch(request.build());
    }

    // 한 문서의 조각을 모두 지운다. 적재할 때 붙인 문서 번호 메타데이터로 찾는다.
    public void delete(Long documentId) {
        vectorStore.delete(new FilterExpressionBuilder().eq(DOCUMENT_ID_KEY, documentId).build());
    }

    // 메타데이터는 잘린 조각에 그대로 이어진다.
    private List<Document> split(List<Document> documents) {
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(chunkSize)
                .withMinChunkSizeChars(MIN_CHUNK_SIZE_CHARS)
                .withMinChunkLengthToEmbed(MIN_CHUNK_LENGTH_TO_EMBED)
                .withMaxNumChunks(MAX_NUM_CHUNKS)
                .withKeepSeparator(true)
                .build();
        return splitter.apply(documents);
    }
}
