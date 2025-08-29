package com.udacity.webcrawler;

import com.udacity.webcrawler.json.CrawlResult;
import com.udacity.webcrawler.parser.PageParser;
import com.udacity.webcrawler.parser.PageParserFactory;

import javax.inject.Inject;
import javax.inject.Provider;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;


final class ParallelWebCrawler implements WebCrawler {
    private final Clock clock;
    private final Duration timeout;
    private final int popularWordCount;
    private final ForkJoinPool pool;
    private final List<Pattern> ignoredUrls;
    private final int maxDepth;
    private final PageParserFactory parserFactory;

    @Inject
    ParallelWebCrawler(
            Clock clock,
            @Timeout Duration timeout,
            @PopularWordCount int popularWordCount,
            @TargetParallelism int threadCount,
            @IgnoredUrls List<Pattern> ignoredUrls,
            @MaxDepth int maxDepth,
            PageParserFactory parserFactory) {
        this.clock = clock;
        this.timeout = timeout;
        this.popularWordCount = popularWordCount;
        this.pool = new ForkJoinPool(Math.min(threadCount, getMaxParallelism()));
        this.ignoredUrls = ignoredUrls;
        this.maxDepth = maxDepth;
        this.parserFactory = parserFactory;
    }

    @Override
    public CrawlResult crawl(List<String> startingUrls) {
        Instant dLine = clock.instant().plus(timeout);
        ConcurrentMap<String, Integer> couNT = new ConcurrentHashMap<>();
        ConcurrentSkipListSet<String> visitedUrls = new ConcurrentSkipListSet<>();
        for (String url : startingUrls) {
            pool.invoke(new InternalCrawler(url, dLine, maxDepth, couNT, visitedUrls));
        }

        if (couNT.isEmpty()) {
            return new CrawlResult.Builder()
                    .setWordCounts(couNT)
                    .setUrlsVisited(visitedUrls.size())
                    .build();
        }

        return new CrawlResult.Builder()
                .setWordCounts(WordCounts.sort(couNT, popularWordCount))
                .setUrlsVisited(visitedUrls.size())
                .build();
    }

    public class InternalCrawler extends RecursiveTask<Boolean> {
        private String url;
        private Instant dLine;
        private int maxDepth;
        private ConcurrentMap<String, Integer> couNT;
        private ConcurrentSkipListSet<String> visitedUrls;

        public InternalCrawler(String url, Instant dLine, int maxDepth, ConcurrentMap<String, Integer> couNT, ConcurrentSkipListSet<String> visitedUrls) {
            this.url = url;
            this.dLine = dLine;
            this.maxDepth = maxDepth;
            this.couNT = couNT;
            this.visitedUrls = visitedUrls;
        }

        @Override
        protected Boolean compute() {
            if (maxDepth == 0 || clock.instant().isAfter(dLine)) {
                return false;
            }
            for (Pattern patTERN : ignoredUrls) {
                if (patTERN.matcher(url).matches()) {
                    return false;
                }
            }
            if (visitedUrls.contains(url)) {
                return false;
            }
            visitedUrls.add(url);
            PageParser.Result res = parserFactory.get(url).parse();

            for (ConcurrentMap.Entry<String, Integer> e : res.getWordCounts().entrySet()) {
                couNT.compute(e.getKey(), (k, v) -> (v == null) ? e.getValue() : e.getValue() + v);
            }
            List<InternalCrawler> subTASKS = new ArrayList<>();
            for (String link : res.getLinks()) {
                subTASKS.add(new InternalCrawler(link, dLine, maxDepth -1, couNT, visitedUrls));
            }
            invokeAll(subTASKS);
            return true;
        }
    }



    @Override
    public int getMaxParallelism() {
        return Runtime.getRuntime().availableProcessors();
    }

}