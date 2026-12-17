/* BYD Radio — station table.
 * FM band: 87.5–108.0 MHz · AM band: 530–1710 kHz
 * Each station carries real, HTTPS internet-radio streams (with fallbacks
 * where a second source is available) so the tuner actually plays audio.
 */
window.BYD_STATIONS = [
  /* ---------------- FM ---------------- */
  {
    id: 'groovesalad', band: 'fm', freq: 88.5,
    name: 'Groove Salad', genre: 'Downtempo',
    desc: 'A nicely chilled plate of ambient beats and grooves.',
    colors: ['#173f3a', '#3f7d6c'],
    streams: [
      'https://ice1.somafm.com/groovesalad-128-mp3',
      'https://ice2.somafm.com/groovesalad-128-mp3'
    ]
  },
  {
    id: 'kexp', band: 'fm', freq: 90.3,
    name: 'KEXP 90.3', genre: 'Indie',
    desc: "Seattle's listener-powered independent music, live around the clock.",
    colors: ['#8a3f12', '#e8a33d'],
    streams: ['https://kexp-mp3-128.streamguys1.com/kexp128.mp3']
  },
  {
    id: 'lush', band: 'fm', freq: 92.7,
    name: 'Lush', genre: 'Vocal electronica',
    desc: 'Sensuous, mellow vocals floating over electronica.',
    colors: ['#7a2f57', '#d96fa6'],
    streams: [
      'https://ice1.somafm.com/lush-128-mp3',
      'https://ice2.somafm.com/lush-128-mp3'
    ]
  },
  {
    id: 'dronezone', band: 'fm', freq: 96.1,
    name: 'Drone Zone', genre: 'Ambient',
    desc: 'Atmospheric ambient with space drones — perfect for deep focus.',
    colors: ['#101b40', '#3b5bdb'],
    streams: [
      'https://ice1.somafm.com/dronezone-128-mp3',
      'https://ice2.somafm.com/dronezone-128-mp3'
    ]
  },
  {
    id: 'secretagent', band: 'fm', freq: 98.7,
    name: 'Secret Agent', genre: 'Spy jazz',
    desc: 'The soundtrack for your stylish, mysterious life.',
    colors: ['#4a4520', '#b0a13a'],
    streams: [
      'https://ice1.somafm.com/secretagent-128-mp3',
      'https://ice2.somafm.com/secretagent-128-mp3'
    ]
  },
  {
    id: 'spacestation', band: 'fm', freq: 101.3,
    name: 'Space Station Soma', genre: 'Electronica',
    desc: 'Modular-synth space music from the Soma galaxy.',
    colors: ['#3d2392', '#00b8d4'],
    streams: [
      'https://ice1.somafm.com/spacestation-128-mp3',
      'https://ice2.somafm.com/spacestation-128-mp3'
    ]
  },
  {
    id: 'indiepop', band: 'fm', freq: 103.9,
    name: 'Indie Pop Rocks!', genre: 'Indie pop',
    desc: 'New and classic indie pop, non-stop.',
    colors: ['#9c1450', '#ff7043'],
    streams: [
      'https://ice1.somafm.com/indiepop-128-mp3',
      'https://ice2.somafm.com/indiepop-128-mp3'
    ]
  },
  {
    id: 'defcon', band: 'fm', freq: 106.7,
    name: 'DEF CON Radio', genre: 'Electronic',
    desc: 'Music for hacking, cons, and cypherpunks.',
    colors: ['#14501e', '#43a047'],
    streams: [
      'https://ice1.somafm.com/defcon-128-mp3',
      'https://ice2.somafm.com/defcon-128-mp3'
    ]
  },

  /* ---------------- AM ---------------- */
  {
    id: 'deepspace', band: 'am', freq: 540,
    name: 'Deep Space One', genre: 'Space ambient',
    desc: 'Deep space ambient transmissions from the outer rim.',
    colors: ['#0d1b3e', '#283593'],
    streams: [
      'https://ice1.somafm.com/deepspaceone-128-mp3',
      'https://ice2.somafm.com/deepspaceone-128-mp3'
    ]
  },
  {
    id: 'npr', band: 'am', freq: 620,
    name: 'NPR News Live', genre: 'News & talk',
    desc: 'Live public radio news, talk, and interviews.',
    colors: ['#6d1616', '#c53030'],
    streams: [
      'https://npr-ice.streamguys1.com/live.mp3',
      'https://stream.live.vc.bbcmedia.co.uk/bbc_world_service'
    ]
  },
  {
    id: 'bbcws', band: 'am', freq: 720,
    name: 'BBC World Service', genre: 'World news',
    desc: 'Global news, analysis, and culture from London.',
    colors: ['#430c0c', '#9b1c1c'],
    streams: [
      'https://stream.live.vc.bbcmedia.co.uk/bbc_world_service',
      'https://npr-ice.streamguys1.com/live.mp3'
    ]
  },
  {
    id: 'fluent', band: 'am', freq: 810,
    name: 'Fluent Jazz', genre: 'Vocal jazz',
    desc: 'Elegant vocal jazz and bossa nova.',
    colors: ['#412c25', '#b08968'],
    streams: [
      'https://ice1.somafm.com/fluent-128-mp3',
      'https://ice2.somafm.com/fluent-128-mp3'
    ]
  },
  {
    id: 'sonicuniverse', band: 'am', freq: 1180,
    name: 'Sonic Universe', genre: 'Jazz',
    desc: 'The wider world of jazz, beyond the mainstream.',
    colors: ['#4d3210', '#d4a017'],
    streams: [
      'https://ice1.somafm.com/sonicuniverse-128-mp3',
      'https://ice2.somafm.com/sonicuniverse-128-mp3'
    ]
  },
  {
    id: 'missioncontrol', band: 'am', freq: 1600,
    name: 'Mission Control', genre: 'Space ambient',
    desc: 'Apollo-era ambient from mission control.',
    colors: ['#1f2a30', '#5f7d8c'],
    streams: [
      'https://ice1.somafm.com/missioncontrol-128-mp3',
      'https://ice2.somafm.com/missioncontrol-128-mp3'
    ]
  }
];
