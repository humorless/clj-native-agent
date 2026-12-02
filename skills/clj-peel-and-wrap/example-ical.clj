(ns app.ical
  "Peel-and-wrap over ical4j: keep its tokenizer (CalendarParserImpl +
  UnfoldingReader), drop its object model (CalendarBuilder, Property
  subclasses, factories). The ContentHandler callbacks already deliver
  name/params/value strings, which is the shape we want."
  (:require [clojure.string :as str])
  (:import (java.io Reader)
           (net.fortuna.ical4j.data CalendarParserImpl ContentHandler UnfoldingReader)))

(set! *warn-on-reflection* true)

(defn- unescape-text
  "RFC 5545 3.3.11 TEXT unescaping: a job CalendarBuilder's Property classes
  did for us, so after peeling it is ours."
  [^String s]
  (str/replace s #"\\([\\;,nN])"
               (fn [[_ c]] (if (#{"n" "N"} c) "\n" c))))

(defn- unquote-param
  "DQUOTE-wrapped parameter values (CN=\"Lin, A\"): another duty we took over."
  [^String v]
  (if (and (>= (count v) 2) (str/starts-with? v "\"") (str/ends-with? v "\""))
    (subs v 1 (dec (count v)))
    v))

(defn- collecting-handler
  "Returns [handler result-volatile]. Builds nested
  {:name :properties [{:name :params :value}] :components [...]} maps."
  []
  (let [stack  (volatile! [{:name "ROOT" :properties [] :components []}])
        prop   (volatile! nil)
        push   (fn [m] (vswap! stack conj m))
        pop!   (fn [] (let [top (peek @stack)]
                        (vswap! stack pop)
                        (vswap! stack #(update % (dec (count %)) update :components conj top))))]
    [(reify ContentHandler
       (startCalendar [_] (push {:name "VCALENDAR" :properties [] :components []}))
       (endCalendar [_] (pop!))
       (startComponent [_ n] (push {:name n :properties [] :components []}))
       (endComponent [_ _] (pop!))
       (startProperty [_ n] (vreset! prop {:name (str/upper-case n) :params {} :value nil}))
       (parameter [_ k v] (vswap! prop assoc-in [:params (str/upper-case k)] (unquote-param v)))
       (propertyValue [_ v] (vswap! prop assoc :value v))
       (endProperty [_ _]
         (let [p @prop]
           (vswap! stack #(update % (dec (count %)) update :properties conj p)))))
     stack]))

(defn read-calendars
  "Parses iCalendar text into plain data. One map per VCALENDAR."
  [^Reader reader]
  (let [[handler stack] (collecting-handler)]
    (.parse (CalendarParserImpl.) (UnfoldingReader. reader 4096) ^ContentHandler handler)
    (:components (peek @stack))))

(defn ->temporal
  "Turns a raw date property into java.time on demand. Pure Clojure over
  java.time; returns nil on a value we cannot read instead of throwing."
  [{:keys [params value]}]
  (try
    (let [tzid (get params "TZID")]
      (cond
        (nil? value) nil
        (or (= "DATE" (get params "VALUE")) (= 8 (count value)))
        (java.time.LocalDate/parse value java.time.format.DateTimeFormatter/BASIC_ISO_DATE)
        (str/ends-with? value "Z")
        (.toInstant (java.time.ZonedDateTime/parse value (.withZone (java.time.format.DateTimeFormatter/ofPattern "yyyyMMdd'T'HHmmssX") java.time.ZoneOffset/UTC)))
        :else
        (let [ldt (java.time.LocalDateTime/parse value (java.time.format.DateTimeFormatter/ofPattern "yyyyMMdd'T'HHmmss"))]
          (if tzid (.atZone ldt (java.time.ZoneId/of tzid)) ldt))))
    (catch java.time.DateTimeException _ nil)))

(def ^:private text-props #{"SUMMARY" "DESCRIPTION" "LOCATION" "COMMENT"})

(defn- prop-value [props n]
  (some #(when (= n (:name %)) (:value %)) props))

(defn- event [{:keys [properties components]}]
  (let [text (fn [n] (some-> (prop-value properties n) unescape-text))]
    {:uid        (prop-value properties "UID")
     :summary    (text "SUMMARY")
     :dtstart    (first (filter #(= "DTSTART" (:name %)) properties))
     :dtend      (first (filter #(= "DTEND" (:name %)) properties))
     :rrule      (prop-value properties "RRULE")
     :attendees  (filterv #(= "ATTENDEE" (:name %)) properties)
     :properties (mapv #(cond-> % (text-props (:name %)) (update :value unescape-text))
                       properties)
     :components components}))

(defn read-events
  "Seq of VEVENT maps. Dates stay as {:name :params :value} until a caller
  asks for java.time (see ->temporal); one bad DTSTART cannot fail the file."
  [reader]
  (for [cal (read-calendars reader)
        c   (:components cal)
        :when (= "VEVENT" (:name c))]
    (event c)))
