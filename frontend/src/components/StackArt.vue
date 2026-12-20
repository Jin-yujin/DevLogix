<template>
  <svg class="stack-art" viewBox="0 0 540 320" aria-hidden="true" fill="none">
    <defs>
      <linearGradient id="tile" x2="1" y2="1">
        <stop stop-color="#aa8aff" />
        <stop offset=".55" stop-color="#8655ee" />
        <stop offset="1" stop-color="#5429bd" />
      </linearGradient>
      <linearGradient id="edge">
        <stop stop-color="#8656e9" />
        <stop offset=".5" stop-color="#6936d7" />
        <stop offset=".51" stop-color="#5327ac" />
        <stop offset="1" stop-color="#391b83" />
      </linearGradient>
      <path
        id="plate"
        d="M136 99Q124 92 136 85L252 23Q270 14 288 23L404 85Q416 92 404 99L288 161Q270 170 252 161Z"
      />
      <path
        id="side"
        d="M130 92V108Q130 112 136 115L252 177Q270 186 288 177L404 115Q410 112 410 108V92L270 155Z"
      />
      <g id="layer">
        <use href="#side" fill="#1f2044" stroke="#7161b7" />
        <use href="#plate" fill="#302954" stroke="#9b84eb" />
        <use
          href="#plate"
          transform="translate(27 9) scale(.9)"
          stroke="#655293"
          stroke-dasharray="4 5"
        />
        <path d="m152 115 25 13" stroke="#a899f2" stroke-width="3" stroke-linecap="round" />
        <path d="m363 131 25-13" stroke="#49e5bf" stroke-dasharray="3 5" stroke-width="4" />
      </g>
    </defs>
    <g stroke="#7463b5" stroke-width="1.4" stroke-linejoin="round">
      <path
        d="m222 91-67-36H95L42 83M195 153l-56 31H77l-43-23M327 191l72 38h46l53 28M317 99l88-48h52l32-18"
      />
      <path d="m224 204-96 52H77M355 166l62-33h66l38-21" stroke="#ad93fe" />
      <path d="m181 221-83 45m249-62 87 47M68 113l131-71m102 235 162-87" stroke-dasharray="3 6" />
      <g fill="#b89bff">
        <circle cx="42" cy="83" r="4" />
        <circle cx="498" cy="257" r="4" />
        <circle cx="489" cy="33" r="4" />
        <circle cx="77" cy="256" r="4" />
      </g>
    </g>
    <use href="#layer" y="110" />
    <use href="#layer" y="55" />
    <use href="#side" fill="url(#edge)" stroke="#a88bff" />
    <use href="#plate" fill="url(#tile)" stroke="#cfb8ff" stroke-width="2" />
    <use
      href="#plate"
      transform="translate(21.6 7.36) scale(.92)"
      stroke="#ffffff"
      stroke-opacity=".3"
    />
    <g
      transform="matrix(1 .52 -1 .52 270 92)"
      stroke="white"
      stroke-width="10"
      stroke-linecap="round"
      stroke-linejoin="round"
    >
      <path d="m-26-25-28 25 28 25M26-25 54 0 26 25M10-37-10 37" />
    </g>
    <g stroke-linecap="round" stroke-linejoin="round">
      <rect x="20" y="129" width="72" height="56" rx="13" fill="#202941" stroke="#63548e" />
      <path d="m39 146 12 11-12 11m20-1h14" stroke="#c2acff" stroke-width="4" />
      <rect x="447" y="101" width="63" height="63" rx="16" fill="#19323e" stroke="#347c76" />
      <path d="m463 133 11 11 20-23" stroke="#49e5bf" stroke-width="5" />
      <path d="M97 66v20m-10-10h20m286 191v14m-7-7h14" stroke="#bba3ff" stroke-width="3" />
    </g>
  </svg>
</template>
