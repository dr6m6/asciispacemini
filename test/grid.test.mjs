import test from 'node:test'
import assert from 'node:assert/strict'
import {execFileSync} from 'node:child_process'
import {mkdirSync,readFileSync} from 'node:fs'
import {createHash} from 'node:crypto'

test('font and all six grids match the desktop assets',()=>{
  mkdirSync('build',{recursive:true})
  execFileSync(process.execPath,['generator/build.mjs','build/test-grids'])
  const bytes=readFileSync('build/test-grids')
  assert.equal(bytes.length,896+6*320*120*4)
  assert.equal(createHash('sha256').update(bytes).digest('hex'),'ebc2e6d4489b13c2b87c5c4455f360fcf76ca80c1b6944a27a522b3639aa718b')
})
